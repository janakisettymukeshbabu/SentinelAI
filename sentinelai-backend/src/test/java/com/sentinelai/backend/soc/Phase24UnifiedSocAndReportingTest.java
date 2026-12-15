package com.sentinelai.backend.soc;

import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.compliance.service.ComplianceFrameworkService;
import com.sentinelai.backend.compliance.dto.response.ComplianceStatisticsResponse;
import com.sentinelai.backend.dashboard.dto.response.SecurityHealthScoreResponse;
import com.sentinelai.backend.dashboard.service.DashboardService;
import com.sentinelai.backend.incident.dto.response.IncidentStatisticsResponse;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.incident.service.IncidentService;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.reporting.dto.request.CreateReportRequest;
import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.mapper.ReportMapper;
import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.model.ReportStatus;
import com.sentinelai.backend.reporting.model.ReportSummary;
import com.sentinelai.backend.reporting.model.ReportType;
import com.sentinelai.backend.reporting.repository.ReportRepository;
import com.sentinelai.backend.reporting.service.ReportServiceImpl;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse;
import com.sentinelai.backend.soc.mapper.SecurityEventMapper;
import com.sentinelai.backend.soc.model.SecurityEvent;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatStatus;
import com.sentinelai.backend.soc.model.ThreatType;
import com.sentinelai.backend.soc.repository.SecurityEventRepository;
import com.sentinelai.backend.soc.service.SecurityEventServiceImpl;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import com.sentinelai.backend.vulnerability.dto.response.VulnerabilityStatisticsResponse;
import com.sentinelai.backend.vulnerability.model.VulnerabilitySeverity;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import com.sentinelai.backend.vulnerability.service.VulnerabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Phase24UnifiedSocAndReportingTest {

    @Mock
    private SecurityEventRepository securityEventRepository;
    @Mock
    private SecurityEventMapper securityEventMapper;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private VulnerabilityRepository vulnerabilityRepository;
    @Mock
    private RiskRepository riskRepository;
    @Mock
    private RemediationTaskRepository remediationTaskRepository;
    @Mock
    private ComplianceGapRepository complianceGapRepository;

    @InjectMocks
    private SecurityEventServiceImpl securityEventService;

    // Reporting mocks
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private SequenceGeneratorService sequenceGeneratorService;
    @Mock
    private UserService userService;
    @Mock
    private DashboardService dashboardService;
    @Mock
    private IncidentService incidentService;
    @Mock
    private VulnerabilityService vulnerabilityService;
    @Mock
    private ComplianceFrameworkService complianceFrameworkService;

    private ReportServiceImpl reportService;
    private ReportMapper reportMapper;

    @BeforeEach
    void setUp() {
        reportMapper = Mappers.getMapper(ReportMapper.class);
        reportService = new ReportServiceImpl(
                reportRepository,
                reportMapper,
                sequenceGeneratorService,
                userService,
                dashboardService,
                incidentService,
                vulnerabilityService,
                complianceFrameworkService,
                riskRepository,
                securityEventRepository,
                remediationTaskRepository,
                complianceGapRepository
        );
    }

    @Test
    @DisplayName("1 & 8. Unified SOC overview returns correct zero metrics when security_events is empty")
    void getUnifiedOverview_emptySecurityEvents_returnsZeroSecMetricsAndRealDomainMetrics() {
        when(incidentRepository.countByDeletedFalseAndStatusIn(any())).thenReturn(5L);
        when(incidentRepository.countByDeletedFalseAndSeverityAndStatusIn(eq(IncidentSeverity.CRITICAL), any())).thenReturn(2L);
        when(vulnerabilityRepository.countByDeletedFalseAndSeverityAndStatusNotIn(eq(VulnerabilitySeverity.CRITICAL), any())).thenReturn(3L);
        when(riskRepository.countByDeletedFalseAndLevelIn(any())).thenReturn(4L);
        when(remediationTaskRepository.countByDeletedFalseAndStatusNotIn(any())).thenReturn(6L);
        when(remediationTaskRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(any(), any())).thenReturn(1L);
        when(complianceGapRepository.countByDeletedFalseAndStatusNot(GapStatus.RESOLVED)).thenReturn(2L);
        when(securityEventRepository.countByDeletedFalse()).thenReturn(0L);

        when(incidentRepository.averageMttr()).thenReturn(15.0);
        when(incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.RESOLVED)).thenReturn(2L);
        when(remediationTaskRepository.findAllByDeletedFalse()).thenReturn(Collections.emptyList());
        when(complianceGapRepository.countByDeletedFalseAndStatusNotAndDueDateBefore(any(), any())).thenReturn(0L);
        when(incidentRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(any(), any())).thenReturn(0L);

        when(incidentRepository.findAllByDeletedFalse()).thenReturn(Collections.emptyList());
        when(complianceGapRepository.findAllByDeletedFalse()).thenReturn(Collections.emptyList());

        UnifiedSocOverviewResponse overview = securityEventService.getUnifiedOverview();

        assertThat(overview).isNotNull();
        assertThat(overview.getActiveIncidents()).isEqualTo(5L);
        assertThat(overview.getCriticalIncidents()).isEqualTo(2L);
        assertThat(overview.getCriticalVulnerabilities()).isEqualTo(3L);
        assertThat(overview.getHighRiskItems()).isEqualTo(4L);
        assertThat(overview.getOpenRemediationTasks()).isEqualTo(6L);
        assertThat(overview.getOverdueRemediationTasks()).isEqualTo(1L);
        assertThat(overview.getOpenComplianceGaps()).isEqualTo(2L);

        // Security events = 0 safeguard
        assertThat(overview.getEventsPerMinute()).isEqualTo(0.0);
        assertThat(overview.getThreatsBlocked24h()).isEqualTo(0L);
        assertThat(overview.getMttrMinutes()).isEqualTo(15.0);
    }

    @Test
    @DisplayName("2-7 & 9-10. Unified SOC overview computes active incidents, MTTR, and SLA accurately")
    void getUnifiedOverview_computesMttrAndSlaWithRemediationTasks() {
        when(incidentRepository.countByDeletedFalseAndStatusIn(any())).thenReturn(8L);
        when(incidentRepository.countByDeletedFalseAndSeverityAndStatusIn(eq(IncidentSeverity.CRITICAL), any())).thenReturn(1L);
        when(vulnerabilityRepository.countByDeletedFalseAndSeverityAndStatusNotIn(eq(VulnerabilitySeverity.CRITICAL), any())).thenReturn(1L);
        when(riskRepository.countByDeletedFalseAndLevelIn(any())).thenReturn(2L);
        when(remediationTaskRepository.countByDeletedFalseAndStatusNotIn(any())).thenReturn(3L);
        when(remediationTaskRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(any(), any())).thenReturn(1L);
        when(complianceGapRepository.countByDeletedFalseAndStatusNot(GapStatus.RESOLVED)).thenReturn(1L);
        when(securityEventRepository.countByDeletedFalse()).thenReturn(0L);

        // MTTR: Incident avg 10 mins (1 resolved incident) + 1 remediation task of 20 mins
        when(incidentRepository.averageMttr()).thenReturn(10.0);
        when(incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.RESOLVED)).thenReturn(1L);

        Instant now = Instant.now();
        RemediationTask closedTask = new RemediationTask();
        closedTask.setStatus(RemediationStatus.CLOSED);
        closedTask.setCreatedAt(now.minus(30, ChronoUnit.MINUTES));
        closedTask.setResolvedAt(now.minus(10, ChronoUnit.MINUTES)); // 20 mins duration
        closedTask.setDueDate(now.minus(5, ChronoUnit.MINUTES)); // overdue

        RemediationTask activeTask = new RemediationTask();
        activeTask.setStatus(RemediationStatus.ASSIGNED);
        activeTask.setDueDate(now.plus(2, ChronoUnit.DAYS));

        when(remediationTaskRepository.findAllByDeletedFalse()).thenReturn(List.of(closedTask, activeTask));

        Incident overdueIncident = new Incident();
        overdueIncident.setStatus(IncidentStatus.OPEN);
        overdueIncident.setDueDate(now.minus(1, ChronoUnit.HOURS)); // overdue
        when(incidentRepository.findAllByDeletedFalse()).thenReturn(List.of(overdueIncident));

        ComplianceGap openGap = new ComplianceGap();
        openGap.setStatus(GapStatus.OPEN);
        openGap.setDueDate(now.plus(1, ChronoUnit.DAYS)); // not overdue
        when(complianceGapRepository.findAllByDeletedFalse()).thenReturn(List.of(openGap));

        when(complianceGapRepository.countByDeletedFalseAndStatusNotAndDueDateBefore(any(), any())).thenReturn(0L);
        when(incidentRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(any(), any())).thenReturn(1L);

        UnifiedSocOverviewResponse overview = securityEventService.getUnifiedOverview();

        // MTTR: (10 + 20) / 2 = 15.0 minutes
        assertThat(overview.getMttrMinutes()).isEqualTo(15.0);

        // Total items with dueDate = 4 (closedTask, activeTask, overdueIncident, openGap)
        // Overdue = 2 (overdueRemediationTask=1 + overdueIncident=1)
        // SLA compliance = (4 - 2) / 4 * 100 = 50.0%
        assertThat(overview.getSlaCompliancePct()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("11. Cross-domain recent activity is aggregated and sorted descending by timestamp")
    void getUnifiedOverview_recentActivityAggregatedAcrossDomains() {
        when(securityEventRepository.countByDeletedFalse()).thenReturn(1L);
        when(securityEventRepository.countByDeletedFalseAndCreatedAtAfter(any())).thenReturn(60L);
        when(securityEventRepository.countByDeletedFalseAndStatusAndCreatedAtAfter(any(), any())).thenReturn(5L);

        Instant now = Instant.now();

        Incident inc = new Incident();
        inc.setId("INC-001");
        inc.setTitle("Phishing Incident");
        inc.setSeverity(IncidentSeverity.HIGH);
        inc.setStatus(IncidentStatus.OPEN);
        inc.setCreatedAt(now.minus(10, ChronoUnit.MINUTES));
        when(incidentRepository.findAllByDeletedFalse()).thenReturn(List.of(inc));

        RemediationTask task = new RemediationTask();
        task.setTaskId("REM-001");
        task.setTitle("Patch Apache Server");
        task.setPriority(RemediationPriority.CRITICAL);
        task.setStatus(RemediationStatus.ASSIGNED);
        task.setCreatedAt(now.minus(5, ChronoUnit.MINUTES));
        when(remediationTaskRepository.findAllByDeletedFalse()).thenReturn(List.of(task));

        ComplianceGap gap = new ComplianceGap();
        gap.setId("GAP-001");
        gap.setTitle("MFA Not Enforced");
        gap.setSeverity(GapSeverity.HIGH);
        gap.setStatus(GapStatus.OPEN);
        gap.setCreatedAt(now.minus(1, ChronoUnit.MINUTES));
        when(complianceGapRepository.findAllByDeletedFalse()).thenReturn(List.of(gap));

        SecurityEvent event = new SecurityEvent();
        event.setId("EVT-001");
        event.setThreatType(ThreatType.BRUTE_FORCE);
        event.setSeverity(ThreatSeverity.HIGH);
        event.setStatus(ThreatStatus.BLOCKED);
        event.setCreatedAt(now.minus(20, ChronoUnit.MINUTES));
        when(securityEventRepository.findAllByDeletedFalse()).thenReturn(List.of(event));

        UnifiedSocOverviewResponse overview = securityEventService.getUnifiedOverview();

        assertThat(overview.getRecentActivity()).isNotEmpty();
        assertThat(overview.getRecentActivity()).hasSize(4);
        // Order should be newest first: GAP (1m ago), TASK (5m ago), INC (10m ago), EVENT (20m ago)
        assertThat(overview.getRecentActivity().get(0).getSource()).isEqualTo("COMPLIANCE_GAP");
        assertThat(overview.getRecentActivity().get(1).getSource()).isEqualTo("REMEDIATION_TASK");
        assertThat(overview.getRecentActivity().get(2).getSource()).isEqualTo("INCIDENT");
        assertThat(overview.getRecentActivity().get(3).getSource()).isEqualTo("SECURITY_EVENT");
    }

    @Test
    @DisplayName("12 & 13. Report generation populates enriched ReportSummary with remediation and compliance metrics")
    void generateReport_enrichesSummaryWithRemediationAndComplianceMetrics() {
        CreateReportRequest request = new CreateReportRequest();
        request.setTitle("Executive Security Posture Q3");
        request.setType("quarterly");
        request.setPeriodLabel("Q3 2026");

        when(sequenceGeneratorService.nextFormattedId(any(), any())).thenReturn("RPT-2026-0001");
        User mockAdmin = new User();
        mockAdmin.setEmail("admin@sentinelai.com");
        when(userService.findById("usr-admin")).thenReturn(mockAdmin);

        when(dashboardService.getHealthScore()).thenReturn(SecurityHealthScoreResponse.builder().overall(85.0).build());
        when(complianceFrameworkService.getStats()).thenReturn(ComplianceStatisticsResponse.builder().overallScore(92.0).build());
        when(incidentService.getStats()).thenReturn(IncidentStatisticsResponse.builder().total(19L).avgResolutionTime(2.5).build());
        when(vulnerabilityService.getStats()).thenReturn(VulnerabilityStatisticsResponse.builder().critical(1L).build());
        when(securityEventRepository.countByDeletedFalseAndStatus(ThreatStatus.BLOCKED)).thenReturn(10L);

        // Enriched repositories
        when(remediationTaskRepository.countByDeletedFalse()).thenReturn(15L);
        when(remediationTaskRepository.countByDeletedFalseAndStatus(RemediationStatus.CLOSED)).thenReturn(12L);
        when(remediationTaskRepository.countByDeletedFalseAndStatusNotInAndDueDateBefore(any(), any())).thenReturn(2L);
        when(complianceGapRepository.countByDeletedFalse()).thenReturn(8L);
        when(complianceGapRepository.countByDeletedFalseAndStatus(GapStatus.RESOLVED)).thenReturn(5L);

        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReportResponse response = reportService.generate(request, "usr-admin");

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("RPT-2026-0001");
        assertThat(response.getTitle()).isEqualTo("Executive Security Posture Q3");
        assertThat(response.getStatus()).isEqualTo("completed");

        assertThat(response.getSummary()).isNotNull();
        assertThat(response.getSummary().getSecurityScore()).isEqualTo(85.0);
        assertThat(response.getSummary().getComplianceScore()).isEqualTo(92.0);
        assertThat(response.getSummary().getIncidentsTotal()).isEqualTo(19L);
        assertThat(response.getSummary().getCriticalVulnerabilities()).isEqualTo(1L);
        assertThat(response.getSummary().getThreatsBlockedTotal()).isEqualTo(10L);

        // Assert enriched fields
        assertThat(response.getSummary().getRemediationTasksTotal()).isEqualTo(15L);
        assertThat(response.getSummary().getRemediationTasksClosed()).isEqualTo(12L);
        assertThat(response.getSummary().getRemediationTasksOverdue()).isEqualTo(2L);
        assertThat(response.getSummary().getComplianceGapsTotal()).isEqualTo(8L);
        assertThat(response.getSummary().getComplianceGapsResolved()).isEqualTo(5L);
    }

    @Test
    @DisplayName("14. Report retrieval returns stored snapshot with enriched fields intact")
    void getReportById_returnsStoredSnapshotWithEnrichedFields() {
        Report report = new Report();
        report.setId("RPT-2026-0099");
        report.setTitle("Monthly Posture Report");
        report.setType(ReportType.MONTHLY);
        report.setStatus(ReportStatus.COMPLETED);
        report.setSummary(ReportSummary.builder()
                .securityScore(88.0)
                .complianceScore(94.0)
                .incidentsTotal(10L)
                .criticalVulnerabilities(2L)
                .avgResolutionTimeHours(1.8)
                .threatsBlockedTotal(42L)
                .remediationTasksTotal(20L)
                .remediationTasksClosed(18L)
                .remediationTasksOverdue(1L)
                .complianceGapsTotal(5L)
                .complianceGapsResolved(4L)
                .build());

        when(reportRepository.findByIdAndDeletedFalse("RPT-2026-0099")).thenReturn(Optional.of(report));

        ReportResponse response = reportService.getById("RPT-2026-0099");

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("RPT-2026-0099");
        assertThat(response.getSummary().getRemediationTasksTotal()).isEqualTo(20L);
        assertThat(response.getSummary().getRemediationTasksClosed()).isEqualTo(18L);
        assertThat(response.getSummary().getRemediationTasksOverdue()).isEqualTo(1L);
        assertThat(response.getSummary().getComplianceGapsTotal()).isEqualTo(5L);
        assertThat(response.getSummary().getComplianceGapsResolved()).isEqualTo(4L);
    }
}
