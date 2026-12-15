package com.sentinelai.backend.soc.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.soc.dto.request.CreateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.SecurityEventFilterRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventStatusRequest;
import com.sentinelai.backend.soc.dto.response.EventVolumePointResponse;
import com.sentinelai.backend.soc.dto.response.SecurityEventResponse;
import com.sentinelai.backend.soc.dto.response.SocStatisticsResponse;
import com.sentinelai.backend.soc.dto.response.ThreatTypeCountResponse;
import com.sentinelai.backend.soc.mapper.SecurityEventMapper;
import com.sentinelai.backend.soc.model.SecurityEvent;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatStatus;
import com.sentinelai.backend.soc.model.ThreatType;
import com.sentinelai.backend.soc.repository.SecurityEventRepository;
import com.sentinelai.backend.soc.repository.SecurityEventRepositoryCustom.HourlyBucket;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse;
import com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse.SocActivityItem;
import com.sentinelai.backend.vulnerability.model.VulnerabilitySeverity;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link SecurityEventService} implementation.
 *
 * <p><strong>Audit:</strong> mutating methods are annotated with
 * {@code @Auditable} - the Module 0 marker, inert until the future Audit &amp;
 * Governance module adds an interceptor, same convention as every other
 * business module.</p>
 *
 * <p><strong>SLA compliance:</strong> computed against documented target
 * response times per severity ({@code SLA_TARGET_MINUTES}) - a real,
 * transparent policy, not an industry-mandated standard. INFO-severity
 * events have no SLA and are excluded from the calculation.</p>
 */
@Service
@RequiredArgsConstructor
public class SecurityEventServiceImpl implements SecurityEventService {

    private static final Map<ThreatSeverity, Long> SLA_TARGET_MINUTES = new EnumMap<>(ThreatSeverity.class);

    static {
        SLA_TARGET_MINUTES.put(ThreatSeverity.CRITICAL, 60L);
        SLA_TARGET_MINUTES.put(ThreatSeverity.HIGH, 240L);
        SLA_TARGET_MINUTES.put(ThreatSeverity.MEDIUM, 1440L);
        SLA_TARGET_MINUTES.put(ThreatSeverity.LOW, 4320L);
    }

    private final SecurityEventRepository securityEventRepository;
    private final SecurityEventMapper securityEventMapper;
    private final IncidentRepository incidentRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final RiskRepository riskRepository;
    private final RemediationTaskRepository remediationTaskRepository;
    private final ComplianceGapRepository complianceGapRepository;

    @Override
    @Auditable(action = "SECURITY_EVENT_CREATED", entityType = "SecurityEvent")
    public SecurityEventResponse create(CreateSecurityEventRequest request) {
        SecurityEvent event = securityEventMapper.toEntity(request);
        event.setStatus(ThreatStatus.NEW);

        SecurityEvent saved = securityEventRepository.save(event);
        return securityEventMapper.toResponse(saved);
    }

    @Override
    public SecurityEventResponse getById(String id) {
        return securityEventMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<SecurityEventResponse> search(SecurityEventFilterRequest filter, Pageable pageable) {
        ThreatSeverity severity = parseSeverityOrNull(filter.getSeverity());
        ThreatStatus status = parseStatusOrNull(filter.getStatus());
        ThreatType threatType = parseThreatTypeOrNull(filter.getThreatType());
        String search = SecurityEventFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<SecurityEvent> page = securityEventRepository.search(severity, status, threatType, search, pageable);
        return page.map(securityEventMapper::toResponse);
    }

    @Override
    @Auditable(action = "SECURITY_EVENT_UPDATED", entityType = "SecurityEvent")
    public SecurityEventResponse update(String id, UpdateSecurityEventRequest request) {
        SecurityEvent event = findActiveOrThrow(id);
        securityEventMapper.updateEntityFromRequest(request, event);
        SecurityEvent saved = securityEventRepository.save(event);
        return securityEventMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "SECURITY_EVENT_DELETED", entityType = "SecurityEvent")
    public void delete(String id) {
        SecurityEvent event = findActiveOrThrow(id);
        event.setDeleted(true);
        securityEventRepository.save(event);
    }

    @Override
    @Auditable(action = "SECURITY_EVENT_STATUS_CHANGED", entityType = "SecurityEvent")
    public SecurityEventResponse updateStatus(String id, UpdateSecurityEventStatusRequest request) {
        SecurityEvent event = findActiveOrThrow(id);
        ThreatStatus newStatus = ThreatStatus.fromValue(request.getStatus());

        if (newStatus.isTerminal() && event.getResolvedAt() == null) {
            event.setResolvedAt(Instant.now());
        }
        if (!newStatus.isTerminal()) {
            event.setResolvedAt(null);
        }
        event.setStatus(newStatus);

        SecurityEvent saved = securityEventRepository.save(event);
        return securityEventMapper.toResponse(saved);
    }

    @Override
    public SocStatisticsResponse getStats() {
        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant oneDayAgo = Instant.now().minus(24, ChronoUnit.HOURS);

        long eventsLastHour = securityEventRepository.countByDeletedFalseAndCreatedAtAfter(oneHourAgo);
        double eventsPerMinute = eventsLastHour / 60.0;

        long threatsBlocked24h = securityEventRepository.countByDeletedFalseAndStatusAndCreatedAtAfter(ThreatStatus.BLOCKED, oneDayAgo);

        long activeAlerts = securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.NEW)
                + securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.MONITORING)
                + securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.INVESTIGATING);

        long investigating = securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.INVESTIGATING);

        double mttrMinutes = securityEventRepository.averageResolutionMinutes();

        double slaCompliancePct = computeSlaCompliance();

        return SocStatisticsResponse.builder()
                .eventsPerMinute(round1(eventsPerMinute))
                .threatsBlocked24h(threatsBlocked24h)
                .activeAlerts(activeAlerts)
                .investigating(investigating)
                .mttrMinutes(round1(mttrMinutes))
                .slaCompliancePct(round1(slaCompliancePct))
                .build();
    }

    @Override
    public List<EventVolumePointResponse> getEventVolume() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        List<HourlyBucket> buckets = securityEventRepository.countByHourSince(since);

        DateTimeFormatter hourKeyFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH").withZone(ZoneOffset.UTC);
        DateTimeFormatter displayFormat = DateTimeFormatter.ofPattern("HH:00").withZone(ZoneOffset.UTC);

        List<EventVolumePointResponse> points = new ArrayList<>();
        ZonedDateTime cursor = ZonedDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS).minusHours(11);

        Map<String, HourlyBucket> byHourKey = new HashMap<>();
        for (HourlyBucket bucket : buckets) {
            byHourKey.put(bucket.hourKey(), bucket);
        }

        for (int i = 0; i < 12; i++) {
            String hourKey = hourKeyFormat.format(cursor);
            HourlyBucket bucket = byHourKey.get(hourKey);

            points.add(EventVolumePointResponse.builder()
                    .name(displayFormat.format(cursor))
                    .events(bucket == null ? 0 : bucket.total())
                    .anomalies(bucket == null ? 0 : bucket.highSeverity())
                    .blocked(bucket == null ? 0 : bucket.blocked())
                    .build());

            cursor = cursor.plusHours(1);
        }
        return points;
    }

    @Override
    public List<ThreatTypeCountResponse> getTopThreatTypes() {
        Instant since = Instant.now().minus(30, ChronoUnit.DAYS);
        Map<ThreatType, Long> counts = securityEventRepository.topThreatTypesSince(since, 6);

        return counts.entrySet().stream()
                .map(entry -> ThreatTypeCountResponse.builder()
                        .name(displayNameFor(entry.getKey()))
                        .value(entry.getValue())
                        .build())
                .toList();
    }

    @Override
    public UnifiedSocOverviewResponse getUnifiedOverview() {
        List<IncidentStatus> activeIncidentStatuses = List.of(IncidentStatus.OPEN, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS);
        long activeIncidents = incidentRepository.countByDeletedFalseAndStatusIn(activeIncidentStatuses);
        long criticalIncidents = incidentRepository.countByDeletedFalseAndSeverityAndStatusIn(IncidentSeverity.CRITICAL, activeIncidentStatuses);

        long criticalVulnerabilities = vulnerabilityRepository.countByDeletedFalseAndSeverityAndStatusNotIn(
                VulnerabilitySeverity.CRITICAL, List.of(VulnerabilityStatus.REMEDIATED));

        long highRiskItems = riskRepository.countByDeletedFalseAndLevelIn(List.of(RiskLevel.CRITICAL, RiskLevel.HIGH));

        long openRemediationTasks = remediationTaskRepository.countByDeletedFalseAndStatusNotIn(List.of(RemediationStatus.CLOSED));

        long overdueRemediationTasks = remediationTaskRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(
                List.of(RemediationStatus.CLOSED), Instant.now());

        long openComplianceGaps = complianceGapRepository.countByDeletedFalseAndStatusNot(GapStatus.RESOLVED);

        long totalSecurityEvents = securityEventRepository.countByDeletedFalse();
        double eventsPerMinute = 0.0;
        long threatsBlocked24h = 0;
        if (totalSecurityEvents > 0) {
            Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
            Instant oneDayAgo = Instant.now().minus(24, ChronoUnit.HOURS);
            long eventsLastHour = securityEventRepository.countByDeletedFalseAndCreatedAtAfter(oneHourAgo);
            eventsPerMinute = eventsLastHour / 60.0;
            threatsBlocked24h = securityEventRepository.countByDeletedFalseAndStatusAndCreatedAtAfter(ThreatStatus.BLOCKED, oneDayAgo);
        }

        double totalResolutionMinutes = 0.0;
        int resolvedCount = 0;

        double avgIncidentMttr = incidentRepository.averageMttr();
        long resolvedIncidents = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.RESOLVED);
        if (resolvedIncidents > 0 && avgIncidentMttr > 0) {
            totalResolutionMinutes += avgIncidentMttr * resolvedIncidents;
            resolvedCount += resolvedIncidents;
        }

        List<RemediationTask> closedTasks = remediationTaskRepository.findAllByDeletedFalse().stream()
                .filter(t -> (t.getStatus() == RemediationStatus.CLOSED || t.getStatus() == RemediationStatus.RESOLVED)
                        && t.getCreatedAt() != null && (t.getResolvedAt() != null || t.getClosedAt() != null))
                .toList();
        for (RemediationTask t : closedTasks) {
            Instant finish = t.getResolvedAt() != null ? t.getResolvedAt() : t.getClosedAt();
            long mins = ChronoUnit.MINUTES.between(t.getCreatedAt(), finish);
            totalResolutionMinutes += Math.max(0, mins);
            resolvedCount++;
        }
        double mttrMinutes = resolvedCount > 0 ? (totalResolutionMinutes / resolvedCount) : 0.0;

        long overdueComplianceGaps = complianceGapRepository.countByDeletedFalseAndStatusNotAndDueDateBefore(GapStatus.RESOLVED, Instant.now());
        long overdueIncidents = incidentRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(
                List.of(IncidentStatus.RESOLVED, IncidentStatus.CLOSED), Instant.now());

        long totalOverdue = overdueRemediationTasks + overdueComplianceGaps + overdueIncidents;

        long totalWithDueDate = 0;
        for (Incident inc : incidentRepository.findAllByDeletedFalse()) {
            if (inc.getDueDate() != null) totalWithDueDate++;
        }
        for (RemediationTask task : remediationTaskRepository.findAllByDeletedFalse()) {
            if (task.getDueDate() != null) totalWithDueDate++;
        }
        for (ComplianceGap gap : complianceGapRepository.findAllByDeletedFalse()) {
            if (gap.getDueDate() != null) totalWithDueDate++;
        }

        double baseSlaCompliance = 100.0;
        if (totalWithDueDate > 0) {
            baseSlaCompliance = Math.max(0.0, (totalWithDueDate - totalOverdue) * 100.0 / totalWithDueDate);
        }

        double finalSla = baseSlaCompliance;
        if (totalSecurityEvents > 0) {
            double secSla = computeSlaCompliance();
            finalSla = (baseSlaCompliance + secSla) / 2.0;
        }

        List<SocActivityItem> activityItems = new ArrayList<>();

        incidentRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant tb = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(inc -> activityItems.add(SocActivityItem.builder()
                        .id(inc.getId())
                        .source("INCIDENT")
                        .title(inc.getTitle() != null ? inc.getTitle() : "Security Incident")
                        .description(inc.getDescription())
                        .severity(inc.getSeverity() != null ? inc.getSeverity().getValue() : "medium")
                        .status(inc.getStatus() != null ? inc.getStatus().getValue() : "open")
                        .timestamp(inc.getUpdatedAt() != null ? inc.getUpdatedAt() : inc.getCreatedAt())
                        .assignee(inc.getAssigneeId())
                        .build()));

        vulnerabilityRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant tb = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(vuln -> activityItems.add(SocActivityItem.builder()
                        .id(vuln.getId())
                        .source("VULNERABILITY")
                        .title(vuln.getTitle() != null ? vuln.getTitle() : (vuln.getCveId() != null ? vuln.getCveId() : "Vulnerability"))
                        .description(vuln.getDescription())
                        .severity(vuln.getSeverity() != null ? vuln.getSeverity().getValue() : "medium")
                        .status(vuln.getStatus() != null ? vuln.getStatus().getValue() : "open")
                        .timestamp(vuln.getUpdatedAt() != null ? vuln.getUpdatedAt() : vuln.getCreatedAt())
                        .assignee(vuln.getPrimaryAssetId())
                        .build()));

        riskRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant tb = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(risk -> activityItems.add(SocActivityItem.builder()
                        .id(risk.getId())
                        .source("RISK")
                        .title(risk.getTitle() != null ? risk.getTitle() : "Risk Assessment")
                        .description(risk.getDescription())
                        .severity(risk.getLevel() != null ? risk.getLevel().getValue() : "medium")
                        .status(risk.getStatus() != null ? risk.getStatus().getValue() : "identified")
                        .timestamp(risk.getUpdatedAt() != null ? risk.getUpdatedAt() : risk.getCreatedAt())
                        .assignee(risk.getOwner())
                        .build()));

        remediationTaskRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant tb = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(task -> activityItems.add(SocActivityItem.builder()
                        .id(task.getTaskId() != null ? task.getTaskId() : task.getId())
                        .source("REMEDIATION_TASK")
                        .title(task.getTitle() != null ? task.getTitle() : "Remediation Task")
                        .description(task.getDescription())
                        .severity(task.getPriority() != null ? task.getPriority().getValue() : "medium")
                        .status(task.getStatus() != null ? task.getStatus().getValue() : "assigned")
                        .timestamp(task.getUpdatedAt() != null ? task.getUpdatedAt() : task.getCreatedAt())
                        .assignee(task.getAssigneeId())
                        .build()));

        complianceGapRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant tb = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(gap -> activityItems.add(SocActivityItem.builder()
                        .id(gap.getId())
                        .source("COMPLIANCE_GAP")
                        .title(gap.getTitle() != null ? gap.getTitle() : "Compliance Gap")
                        .description(gap.getDescription())
                        .severity(gap.getSeverity() != null ? gap.getSeverity().getValue() : "medium")
                        .status(gap.getStatus() != null ? gap.getStatus().getValue() : "open")
                        .timestamp(gap.getUpdatedAt() != null ? gap.getUpdatedAt() : gap.getCreatedAt())
                        .assignee(gap.getAssigneeId() != null ? gap.getAssigneeId() : gap.getOwner())
                        .build()));

        securityEventRepository.findAllByDeletedFalse().stream()
                .sorted((a, b) -> {
                    Instant ta = a.getCreatedAt();
                    Instant tb = b.getCreatedAt();
                    if (ta == null && tb == null) return 0;
                    if (ta == null) return 1;
                    if (tb == null) return -1;
                    return tb.compareTo(ta);
                })
                .limit(10)
                .forEach(ev -> activityItems.add(SocActivityItem.builder()
                        .id(ev.getId())
                        .source("SECURITY_EVENT")
                        .title(ev.getThreatType() != null ? displayNameFor(ev.getThreatType()) : "Security Event")
                        .description(ev.getDescription())
                        .severity(ev.getSeverity() != null ? ev.getSeverity().getValue() : "medium")
                        .status(ev.getStatus() != null ? ev.getStatus().getValue() : "new")
                        .timestamp(ev.getCreatedAt())
                        .build()));

        activityItems.sort((a, b) -> {
            if (a.getTimestamp() == null && b.getTimestamp() == null) return 0;
            if (a.getTimestamp() == null) return 1;
            if (b.getTimestamp() == null) return -1;
            return b.getTimestamp().compareTo(a.getTimestamp());
        });

        List<SocActivityItem> topActivity = activityItems.stream().limit(25).toList();

        return UnifiedSocOverviewResponse.builder()
                .activeIncidents(activeIncidents)
                .criticalIncidents(criticalIncidents)
                .criticalVulnerabilities(criticalVulnerabilities)
                .highRiskItems(highRiskItems)
                .openRemediationTasks(openRemediationTasks)
                .overdueRemediationTasks(overdueRemediationTasks)
                .openComplianceGaps(openComplianceGaps)
                .eventsPerMinute(round1(eventsPerMinute))
                .threatsBlocked24h(threatsBlocked24h)
                .mttrMinutes(round1(mttrMinutes))
                .slaCompliancePct(round1(finalSla))
                .recentActivity(topActivity)
                .build();
    }

    // --- helpers ---

    private SecurityEvent findActiveOrThrow(String id) {
        return securityEventRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("SecurityEvent", id));
    }

    private double computeSlaCompliance() {
        List<SecurityEvent> terminalEvents = securityEventRepository.findAllByDeletedFalse().stream()
                .filter(event -> event.getStatus().isTerminal() && event.getResolvedAt() != null)
                .filter(event -> event.getSeverity() != ThreatSeverity.INFO)
                .toList();

        if (terminalEvents.isEmpty()) {
            return 100.0;
        }

        long compliant = terminalEvents.stream()
                .filter(event -> {
                    Long targetMinutes = SLA_TARGET_MINUTES.get(event.getSeverity());
                    if (targetMinutes == null) {
                        return true;
                    }
                    long actualMinutes = ChronoUnit.MINUTES.between(event.getCreatedAt(), event.getResolvedAt());
                    return actualMinutes <= targetMinutes;
                })
                .count();

        return compliant * 100.0 / terminalEvents.size();
    }

    private String displayNameFor(ThreatType type) {
        String[] words = type.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private ThreatSeverity parseSeverityOrNull(String value) {
        if (SecurityEventFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ThreatSeverity.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid severity: " + value);
        }
    }

    private ThreatStatus parseStatusOrNull(String value) {
        if (SecurityEventFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ThreatStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }

    private ThreatType parseThreatTypeOrNull(String value) {
        if (SecurityEventFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ThreatType.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid threat type: " + value);
        }
    }
}
