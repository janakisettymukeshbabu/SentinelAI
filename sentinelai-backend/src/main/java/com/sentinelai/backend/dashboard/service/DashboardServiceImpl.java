package com.sentinelai.backend.dashboard.service;

import com.sentinelai.backend.asset.model.AssetStatus;
import com.sentinelai.backend.asset.repository.AssetRepository;
import com.sentinelai.backend.compliance.dto.response.ComplianceFrameworkSummaryResponse;
import com.sentinelai.backend.compliance.service.ComplianceFrameworkService;
import com.sentinelai.backend.dashboard.dto.response.ComplianceByFrameworkPointResponse;
import com.sentinelai.backend.dashboard.dto.response.HealthCategoryResponse;
import com.sentinelai.backend.dashboard.dto.response.KpiMetricResponse;
import com.sentinelai.backend.dashboard.dto.response.RecentActivityItemResponse;
import com.sentinelai.backend.dashboard.dto.response.SecurityHealthScoreResponse;
import com.sentinelai.backend.dashboard.dto.response.SeverityDistributionPointResponse;
import com.sentinelai.backend.dashboard.dto.response.ThreatTrendPointResponse;
import com.sentinelai.backend.dashboard.repository.DashboardRepository;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.repository.UserRepository;
import com.sentinelai.backend.vulnerability.model.Vulnerability;
import com.sentinelai.backend.vulnerability.model.VulnerabilitySeverity;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Default {@link DashboardService} implementation.
 *
 * <p>Every number here is computed live from other modules' existing,
 * unmodified repositories/services - nothing is fabricated or cached. Where
 * a repository doesn't already expose exactly the count needed (MFA
 * adoption, recent logins), this class fetches via an already-existing
 * method ({@code findAllByDeletedFalse()}) and computes in-memory rather
 * than adding a new derived-query method to another module's repository -
 * acceptable for a dashboard-summary read given this platform's expected
 * data scale, and avoids touching Modules 0-6 at all.</p>
 */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final int TREND_MONTHS = 7;
    private static final int RECENT_ACTIVITY_LIMIT = 8;
    private static final int RECENT_PER_SOURCE = 5;

    private final AssetRepository assetRepository;
    private final IncidentRepository incidentRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final RiskRepository riskRepository;
    private final ComplianceFrameworkService complianceFrameworkService;
    private final UserRepository userRepository;
    private final DashboardRepository dashboardRepository;

    @Override
    public List<KpiMetricResponse> getKpiMetrics() {
        long totalAssets = assetRepository.countByDeletedFalse();

        long openIncidents = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.OPEN)
                + incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.IN_PROGRESS)
                + incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.PENDING);

        long criticalVulns = vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.CRITICAL);

        double complianceScore = complianceFrameworkService.getStats().getOverallScore();

        List<User> activeUsers = userRepository.findAllByDeletedFalse();
        long mfaEnabledCount = activeUsers.stream().filter(User::isMfaEnabled).count();
        double mfaAdoptionPct = activeUsers.isEmpty() ? 0.0 : (mfaEnabledCount * 100.0 / activeUsers.size());

        return List.of(
                KpiMetricResponse.builder()
                        .id("open-incidents").label("Open Incidents")
                        .value(String.valueOf(openIncidents))
                        .color("error").description("Requiring attention")
                        .build(),
                KpiMetricResponse.builder()
                        .id("critical-vulns").label("Critical Vulnerabilities")
                        .value(String.valueOf(criticalVulns))
                        .color("error").description("Across all severities tracked")
                        .build(),
                KpiMetricResponse.builder()
                        .id("compliance-score").label("Compliance Score")
                        .value(formatPercent(complianceScore))
                        .color("tertiary").description("Across all frameworks")
                        .build(),
                KpiMetricResponse.builder()
                        .id("assets-monitored").label("Assets Monitored")
                        .value(String.valueOf(totalAssets))
                        .color("primary").description("Total managed assets")
                        .build(),
                KpiMetricResponse.builder()
                        .id("mfa-adoption").label("MFA Adoption")
                        .value(formatPercent(mfaAdoptionPct))
                        .color("secondary").description("Active users with MFA enabled")
                        .build()
        );
    }

    @Override
    public List<ThreatTrendPointResponse> getThreatTrend() {
        List<YearMonth> months = lastNMonths(TREND_MONTHS);
        Instant since = months.get(0).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<String, Long> incidentsByMonth = dashboardRepository.countByMonth("incidents", since);
        Map<String, Long> vulnsByMonth = dashboardRepository.countByMonth("vulnerabilities", since);

        List<ThreatTrendPointResponse> points = new ArrayList<>();
        for (YearMonth month : months) {
            String key = month.toString(); // yyyy-MM
            points.add(ThreatTrendPointResponse.builder()
                    .name(monthLabel(month))
                    .incidents(incidentsByMonth.getOrDefault(key, 0L))
                    .vulnerabilitiesDiscovered(vulnsByMonth.getOrDefault(key, 0L))
                    .build());
        }
        return points;
    }

    @Override
    public List<SeverityDistributionPointResponse> getSeverityDistribution() {
        long critical = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.CRITICAL)
                + vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.CRITICAL);
        long high = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.HIGH)
                + vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.HIGH);
        long medium = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.MEDIUM)
                + vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.MEDIUM);
        long low = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.LOW)
                + vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.LOW);

        return List.of(
                SeverityDistributionPointResponse.builder().name("Critical").value(critical).color("#ffb4ab").build(),
                SeverityDistributionPointResponse.builder().name("High").value(high).color("#f59e0b").build(),
                SeverityDistributionPointResponse.builder().name("Medium").value(medium).color("#fbbf24").build(),
                SeverityDistributionPointResponse.builder().name("Low").value(low).color("#60a5fa").build()
        );
    }

    @Override
    public List<ComplianceByFrameworkPointResponse> getComplianceByFramework() {
        List<ComplianceFrameworkSummaryResponse> summaries = complianceFrameworkService.getAllSummaries();
        return summaries.stream()
                .map(summary -> ComplianceByFrameworkPointResponse.builder()
                        .name(summary.getDisplayName())
                        .score(summary.getScore())
                        .controls(summary.getTotalControls())
                        .build())
                .toList();
    }

    @Override
    public SecurityHealthScoreResponse getHealthScore() {
        double assetHealth = percentOf(
                assetRepository.countByDeletedFalseAndStatus(AssetStatus.ACTIVE),
                assetRepository.countByDeletedFalse());

        long unresolvedIncidents = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.OPEN)
                + incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.IN_PROGRESS)
                + incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.PENDING);
        double incidentResponseHealth = 100.0 - percentOf(unresolvedIncidents, incidentRepository.countByDeletedFalse());

        double vulnerabilityHealth = 100.0 - percentOf(
                vulnerabilityRepository.countByDeletedFalseAndSeverity(VulnerabilitySeverity.CRITICAL),
                vulnerabilityRepository.countByDeletedFalse());

        double complianceHealth = complianceFrameworkService.getStats().getOverallScore();

        long highRiskCount = riskRepository.countByDeletedFalseAndLevel(RiskLevel.CRITICAL)
                + riskRepository.countByDeletedFalseAndLevel(RiskLevel.HIGH);
        double riskHealth = 100.0 - percentOf(highRiskCount, riskRepository.countByDeletedFalse());

        List<HealthCategoryResponse> categories = List.of(
                HealthCategoryResponse.builder().name("Asset Health").score(round1(assetHealth)).max(100).build(),
                HealthCategoryResponse.builder().name("Incident Response").score(round1(incidentResponseHealth)).max(100).build(),
                HealthCategoryResponse.builder().name("Vulnerability Management").score(round1(vulnerabilityHealth)).max(100).build(),
                HealthCategoryResponse.builder().name("Compliance Posture").score(round1(complianceHealth)).max(100).build(),
                HealthCategoryResponse.builder().name("Risk Management").score(round1(riskHealth)).max(100).build()
        );

        double overall = categories.stream().mapToDouble(HealthCategoryResponse::getScore).average().orElse(0.0);

        return SecurityHealthScoreResponse.builder()
                .overall(round1(overall))
                .categories(categories)
                .build();
    }

    @Override
    public List<RecentActivityItemResponse> getRecentActivity() {
        List<RecentActivityItemResponse> items = new ArrayList<>();

        Sort recentFirst = Sort.by(Sort.Direction.DESC, "createdAt");
        PageRequest topFew = PageRequest.of(0, RECENT_PER_SOURCE, recentFirst);

        for (Incident incident : incidentRepository.findAllByDeletedFalse(topFew).getContent()) {
            items.add(RecentActivityItemResponse.builder()
                    .timestamp(incident.getCreatedAt().toString())
                    .event("Incident reported: " + incident.getTitle())
                    .type(severityToActivityType(incident.getSeverity() == IncidentSeverity.CRITICAL
                            || incident.getSeverity() == IncidentSeverity.HIGH))
                    .build());
        }

        for (Vulnerability vulnerability : vulnerabilityRepository.findAllByDeletedFalse(topFew).getContent()) {
            items.add(RecentActivityItemResponse.builder()
                    .timestamp(vulnerability.getCreatedAt().toString())
                    .event("Vulnerability discovered: " + vulnerability.getTitle())
                    .type(severityToActivityType(vulnerability.getSeverity() == VulnerabilitySeverity.CRITICAL))
                    .build());
        }

        for (Risk risk : riskRepository.findAllByDeletedFalse(topFew).getContent()) {
            items.add(RecentActivityItemResponse.builder()
                    .timestamp(risk.getCreatedAt().toString())
                    .event("Risk identified: " + risk.getTitle())
                    .type(severityToActivityType(risk.getLevel() == RiskLevel.CRITICAL || risk.getLevel() == RiskLevel.HIGH))
                    .build());
        }

        for (var asset : assetRepository.findAllByDeletedFalse(topFew).getContent()) {
            items.add(RecentActivityItemResponse.builder()
                    .timestamp(asset.getCreatedAt().toString())
                    .event("New asset discovered: " + asset.getName())
                    .type("info")
                    .build());
        }

        userRepository.findAllByDeletedFalse().stream()
                .filter(user -> user.getLastLogin() != null)
                .sorted(Comparator.comparing(User::getLastLogin).reversed())
                .limit(RECENT_PER_SOURCE)
                .forEach(user -> items.add(RecentActivityItemResponse.builder()
                        .timestamp(user.getLastLogin().toString())
                        .event("User login: " + user.getEmail())
                        .type("info")
                        .build()));

        return items.stream()
                .sorted(Comparator.comparing(RecentActivityItemResponse::getTimestamp).reversed())
                .limit(RECENT_ACTIVITY_LIMIT)
                .toList();
    }

    // --- helpers ---

    private List<YearMonth> lastNMonths(int n) {
        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        List<YearMonth> months = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            months.add(current.minusMonths(i));
        }
        return months;
    }

    private String monthLabel(YearMonth month) {
        String shortMonth = month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        return shortMonth + " " + month.getYear();
    }

    private double percentOf(long part, long total) {
        return total == 0 ? 0.0 : (part * 100.0 / total);
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String formatPercent(double value) {
        return Math.round(value) + "%";
    }

    private String severityToActivityType(boolean highSeverity) {
        return highSeverity ? "error" : "warning";
    }
}
