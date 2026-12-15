package com.sentinelai.backend.reporting.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.service.ComplianceFrameworkService;
import com.sentinelai.backend.dashboard.service.DashboardService;
import com.sentinelai.backend.incident.service.IncidentService;
import com.sentinelai.backend.reporting.dto.request.CreateReportRequest;
import com.sentinelai.backend.reporting.dto.request.ReportFilterRequest;
import com.sentinelai.backend.reporting.dto.response.PostureTrendPointResponse;
import com.sentinelai.backend.reporting.dto.response.ReportKpiResponse;
import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.dto.response.RiskDistributionSliceResponse;
import com.sentinelai.backend.reporting.mapper.ReportMapper;
import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.model.ReportStatus;
import com.sentinelai.backend.reporting.model.ReportSummary;
import com.sentinelai.backend.reporting.model.ReportType;
import com.sentinelai.backend.reporting.repository.ReportRepository;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.soc.model.ThreatStatus;
import com.sentinelai.backend.soc.repository.SecurityEventRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import com.sentinelai.backend.vulnerability.service.VulnerabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link ReportService} implementation.
 *
 * <p><strong>Generation is synchronous</strong>: every field in
 * {@link ReportSummary} is computed live, in this request, from other
 * modules' existing services/repositories - nothing is fabricated. If any of
 * those calls fails, the report is saved with {@link ReportStatus#FAILED}
 * and the exception message as {@code failureReason} rather than the whole
 * request failing - a partially-unavailable platform should still let an
 * executive see *that* generation failed, not get a raw 500.</p>
 *
 * <p><strong>KPI labels</strong> intentionally differ slightly from the
 * frontend mock's ("Incidents YTD" / "Threats Blocked" 4.2M) since this
 * platform has no date-bounded "year to date" query or anywhere near that
 * volume of events - see {@link ReportSummary}'s Javadoc for the same
 * reasoning already applied there. The {@code id} values match exactly
 * ({@code score/incidents/compliance/vulns/mttr/blocked}); only the labels
 * are adjusted for accuracy.</p>
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final String SEQUENCE_NAME = "report_seq";
    private static final String ID_PREFIX = "RPT";
    private static final int POSTURE_TREND_LIMIT = 8;

    private static final Map<RiskCategory, String> RISK_CATEGORY_COLORS = new EnumMap<>(RiskCategory.class);

    static {
        RISK_CATEGORY_COLORS.put(RiskCategory.TECHNICAL, "#b4c5ff");
        RISK_CATEGORY_COLORS.put(RiskCategory.OPERATIONAL, "#4cd7f6");
        RISK_CATEGORY_COLORS.put(RiskCategory.COMPLIANCE, "#d0bcff");
        RISK_CATEGORY_COLORS.put(RiskCategory.STRATEGIC, "#f59e0b");
        RISK_CATEGORY_COLORS.put(RiskCategory.FINANCIAL, "#ffb4ab");
        RISK_CATEGORY_COLORS.put(RiskCategory.REPUTATIONAL, "#60a5fa");
    }

    private final ReportRepository reportRepository;
    private final ReportMapper reportMapper;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final UserService userService;
    private final DashboardService dashboardService;
    private final IncidentService incidentService;
    private final VulnerabilityService vulnerabilityService;
    private final ComplianceFrameworkService complianceFrameworkService;
    private final RiskRepository riskRepository;
    private final SecurityEventRepository securityEventRepository;
    private final RemediationTaskRepository remediationTaskRepository;
    private final ComplianceGapRepository complianceGapRepository;

    @Override
    @Auditable(action = "REPORT_GENERATED", entityType = "Report")
    public ReportResponse generate(CreateReportRequest request, String requestedByUserId) {
        Report report = new Report();
        report.setId(sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX));
        report.setTitle(request.getTitle());
        report.setType(ReportType.fromValue(request.getType()));
        report.setPeriodLabel(request.getPeriodLabel());
        report.setGeneratedByUserId(requestedByUserId);
        report.setGeneratedByName(resolveUserDisplayName(requestedByUserId));

        try {
            report.setSummary(buildSummary());
            report.setPages(estimatePageCount(report.getType()));
            report.setStatus(ReportStatus.COMPLETED);
        } catch (Exception ex) {
            report.setStatus(ReportStatus.FAILED);
            report.setFailureReason(ex.getMessage());
            report.setPages(0);
        }

        Report saved = reportRepository.save(report);
        return reportMapper.toResponse(saved);
    }

    @Override
    public ReportResponse getById(String id) {
        return reportMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<ReportResponse> search(ReportFilterRequest filter, Pageable pageable) {
        ReportType type = parseTypeOrNull(filter.getType());
        ReportStatus status = parseStatusOrNull(filter.getStatus());
        String search = ReportFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<Report> page = reportRepository.search(type, status, search, pageable);
        return page.map(reportMapper::toResponse);
    }

    @Override
    @Auditable(action = "REPORT_DELETED", entityType = "Report")
    public void delete(String id) {
        Report report = findActiveOrThrow(id);
        report.setDeleted(true);
        reportRepository.save(report);
    }

    @Override
    public List<ReportKpiResponse> getKpis() {
        ReportSummary summary = buildSummary();

        return List.of(
                ReportKpiResponse.builder()
                        .id("score").label("Security Score")
                        .value(Math.round(summary.getSecurityScore()) + "/100")
                        .color("primary")
                        .build(),
                ReportKpiResponse.builder()
                        .id("incidents").label("Total Incidents")
                        .value(String.valueOf(summary.getIncidentsTotal()))
                        .color("error")
                        .build(),
                ReportKpiResponse.builder()
                        .id("compliance").label("Compliance")
                        .value(Math.round(summary.getComplianceScore()) + "%")
                        .color("tertiary")
                        .build(),
                ReportKpiResponse.builder()
                        .id("vulns").label("Critical Vulnerabilities")
                        .value(String.valueOf(summary.getCriticalVulnerabilities()))
                        .color("error")
                        .build(),
                ReportKpiResponse.builder()
                        .id("mttr").label("Avg MTTR")
                        .value(String.format("%.1fh", summary.getAvgResolutionTimeHours()))
                        .color("primary")
                        .build(),
                ReportKpiResponse.builder()
                        .id("blocked").label("Threats Blocked")
                        .value(String.valueOf(summary.getThreatsBlockedTotal()))
                        .color("tertiary")
                        .build()
        );
    }

    @Override
    public List<RiskDistributionSliceResponse> getRiskDistribution() {
        List<Risk> risks = riskRepository.findAllByDeletedFalse();

        Map<RiskCategory, Long> byCategory = new EnumMap<>(RiskCategory.class);
        for (Risk risk : risks) {
            if (risk.getCategory() != null) {
                byCategory.merge(risk.getCategory(), 1L, Long::sum);
            }
        }

        return byCategory.entrySet().stream()
                .map(entry -> RiskDistributionSliceResponse.builder()
                        .name(displayName(entry.getKey()))
                        .value(entry.getValue())
                        .color(RISK_CATEGORY_COLORS.get(entry.getKey()))
                        .build())
                .toList();
    }

    @Override
    public List<PostureTrendPointResponse> getPostureTrend() {
        return reportRepository.findRecentCompletedOldestFirst(POSTURE_TREND_LIMIT).stream()
                .filter(report -> report.getSummary() != null)
                .map(report -> PostureTrendPointResponse.builder()
                        .name(report.getPeriodLabel())
                        .score(report.getSummary().getSecurityScore())
                        .compliance(report.getSummary().getComplianceScore())
                        .build())
                .toList();
    }

    // --- helpers ---

    private ReportSummary buildSummary() {
        double securityScore = dashboardService.getHealthScore().getOverall();
        double complianceScore = complianceFrameworkService.getStats().getOverallScore();
        long incidentsTotal = incidentService.getStats().getTotal();
        long criticalVulnerabilities = vulnerabilityService.getStats().getCritical();
        double avgResolutionTimeHours = incidentService.getStats().getAvgResolutionTime();
        long threatsBlockedTotal = securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.BLOCKED);

        long remediationTasksTotal = remediationTaskRepository.countByDeletedFalse();
        long remediationTasksClosed = remediationTaskRepository.countByDeletedFalseAndStatus(RemediationStatus.CLOSED);
        long remediationTasksOverdue = remediationTaskRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(
                List.of(RemediationStatus.CLOSED), Instant.now());

        long complianceGapsTotal = complianceGapRepository.countByDeletedFalse();
        long complianceGapsResolved = complianceGapRepository.countByDeletedFalseAndStatus(GapStatus.RESOLVED);

        return ReportSummary.builder()
                .securityScore(securityScore)
                .complianceScore(complianceScore)
                .incidentsTotal(incidentsTotal)
                .criticalVulnerabilities(criticalVulnerabilities)
                .avgResolutionTimeHours(avgResolutionTimeHours)
                .threatsBlockedTotal(threatsBlockedTotal)
                .remediationTasksTotal(remediationTasksTotal)
                .remediationTasksClosed(remediationTasksClosed)
                .remediationTasksOverdue(remediationTasksOverdue)
                .complianceGapsTotal(complianceGapsTotal)
                .complianceGapsResolved(complianceGapsResolved)
                .build();
    }

    /** Deterministic, documented page-count estimate - no PDF is actually rendered by this module. */
    private int estimatePageCount(ReportType type) {
        return switch (type) {
            case WEEKLY -> 8;
            case MONTHLY -> 15;
            case QUARTERLY -> 24;
            case SEMI_ANNUAL -> 38;
            case ANNUAL -> 50;
            case CUSTOM -> 20;
        };
    }

    private String resolveUserDisplayName(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        try {
            User user = userService.findById(userId);
            return user.getEmail();
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private String displayName(RiskCategory category) {
        String lower = category.name().toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private Report findActiveOrThrow(String id) {
        return reportRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Report", id));
    }

    private ReportType parseTypeOrNull(String value) {
        if (ReportFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ReportType.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid report type: " + value);
        }
    }

    private ReportStatus parseStatusOrNull(String value) {
        if (ReportFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ReportStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid report status: " + value);
        }
    }
}
