package com.sentinelai.backend.soc;

import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.reporting.dto.request.CreateReportRequest;
import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.repository.ReportRepository;
import com.sentinelai.backend.reporting.service.ReportService;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse;
import com.sentinelai.backend.soc.repository.SecurityEventRepository;
import com.sentinelai.backend.soc.service.SecurityEventService;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.repository.UserRepository;
import com.sentinelai.backend.vulnerability.model.VulnerabilitySeverity;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class Phase24E2ERealMongoIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private SecurityEventService securityEventService;

    @Autowired
    private SecurityEventRepository securityEventRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private VulnerabilityRepository vulnerabilityRepository;

    @Autowired
    private RiskRepository riskRepository;

    @Autowired
    private RemediationTaskRepository remediationTaskRepository;

    @Autowired
    private ComplianceGapRepository complianceGapRepository;

    @Autowired
    private ReportService reportService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Phase 2.4 E2E: Unified SOC Overview and Executive Report Generation on Real MongoDB")
    void testPhase24UnifiedSocAndReportGenerationE2E() {
        // Step 0: Real MongoDB Environment Validation
        String dbName = mongoTemplate.getDb().getName();
        assertEquals("sentinelai_dev", dbName, "Database must be sentinelai_dev");

        // Verify security_events has 0 records and no fake events exist
        long securityEventsCount = securityEventRepository.countByDeletedFalse();
        assertEquals(0, securityEventsCount, "security_events must contain 0 records per Phase 2.4 safeguard");

        // Step 1: Query GET /api/v1/soc/overview via service
        UnifiedSocOverviewResponse socOverview = securityEventService.getUnifiedOverview();
        assertNotNull(socOverview);

        // Verify values against real MongoDB counts
        long expectedActiveIncidents = incidentRepository.countByDeletedFalseAndStatusIn(
                List.of(IncidentStatus.OPEN, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS));
        long expectedCriticalIncidents = incidentRepository.countByDeletedFalseAndSeverityAndStatusIn(
                IncidentSeverity.CRITICAL, List.of(IncidentStatus.OPEN, IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS));
        long expectedCriticalVulns = vulnerabilityRepository.countByDeletedFalseAndSeverityAndStatusNotIn(
                VulnerabilitySeverity.CRITICAL, List.of(VulnerabilityStatus.REMEDIATED));
        long expectedHighRisks = riskRepository.countByDeletedFalseAndLevelIn(
                List.of(RiskLevel.CRITICAL, RiskLevel.HIGH));
        long expectedOpenRemediations = remediationTaskRepository.countByDeletedFalseAndStatusNotIn(
                List.of(RemediationStatus.CLOSED));
        long expectedOpenGaps = complianceGapRepository.countByDeletedFalseAndStatusNot(
                GapStatus.RESOLVED);

        assertEquals(expectedActiveIncidents, socOverview.getActiveIncidents());
        assertEquals(expectedCriticalIncidents, socOverview.getCriticalIncidents());
        assertEquals(expectedCriticalVulns, socOverview.getCriticalVulnerabilities());
        assertEquals(expectedHighRisks, socOverview.getHighRiskItems());
        assertEquals(expectedOpenRemediations, socOverview.getOpenRemediationTasks());
        assertEquals(expectedOpenGaps, socOverview.getOpenComplianceGaps());

        // Safeguard 5 assertions: security event metrics must be zero
        assertEquals(0.0, socOverview.getEventsPerMinute());
        assertEquals(0, socOverview.getThreatsBlocked24h());

        // MTTR and SLA assertions
        assertTrue(socOverview.getMttrMinutes() >= 0.0);
        assertTrue(socOverview.getSlaCompliancePct() >= 0.0 && socOverview.getSlaCompliancePct() <= 100.0);

        // Recent activity check: must contain real activities across domains
        assertNotNull(socOverview.getRecentActivity());
        assertFalse(socOverview.getRecentActivity().isEmpty(), "Recent activity feed must contain real cross-domain records");

        // Step 2: Executive Report Generation
        User adminUser = userRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No users found in sentinelai_dev"));
        String adminUserId = adminUser.getId();

        CreateReportRequest reportRequest = new CreateReportRequest();
        reportRequest.setTitle("Phase 2.4 Executive Posture Test Report");
        reportRequest.setType("quarterly");
        reportRequest.setPeriodLabel("Q3 2026");

        ReportResponse generatedReport = reportService.generate(reportRequest, adminUserId);
        assertNotNull(generatedReport);
        assertNotNull(generatedReport.getId());
        assertEquals("Phase 2.4 Executive Posture Test Report", generatedReport.getTitle());
        assertEquals("completed", generatedReport.getStatus());

        // Verify enriched ReportSummary on generated report
        assertNotNull(generatedReport.getSummary());
        long expectedRemTotal = remediationTaskRepository.countByDeletedFalse();
        long expectedRemClosed = remediationTaskRepository.countByDeletedFalseAndStatus(RemediationStatus.CLOSED);
        long expectedGapsTotal = complianceGapRepository.countByDeletedFalse();
        long expectedGapsResolved = complianceGapRepository.countByDeletedFalseAndStatus(GapStatus.RESOLVED);

        assertEquals(expectedRemTotal, generatedReport.getSummary().getRemediationTasksTotal());
        assertEquals(expectedRemClosed, generatedReport.getSummary().getRemediationTasksClosed());
        assertEquals(expectedGapsTotal, generatedReport.getSummary().getComplianceGapsTotal());
        assertEquals(expectedGapsResolved, generatedReport.getSummary().getComplianceGapsResolved());

        // Verify report is actually persisted in MongoDB reports collection
        Report persistedReport = reportRepository.findById(generatedReport.getId()).orElse(null);
        assertNotNull(persistedReport);
        assertNotNull(persistedReport.getSummary());
        assertEquals(expectedRemTotal, persistedReport.getSummary().getRemediationTasksTotal());
        assertEquals(expectedRemClosed, persistedReport.getSummary().getRemediationTasksClosed());
        assertEquals(expectedGapsTotal, persistedReport.getSummary().getComplianceGapsTotal());
        assertEquals(expectedGapsResolved, persistedReport.getSummary().getComplianceGapsResolved());

        // Step 3: GET /api/v1/reporting/reports/{id}
        ReportResponse retrievedReport = reportService.getById(generatedReport.getId());
        assertNotNull(retrievedReport);
        assertEquals(generatedReport.getId(), retrievedReport.getId());
        assertEquals(generatedReport.getSummary().getSecurityScore(), retrievedReport.getSummary().getSecurityScore());
        assertEquals(generatedReport.getSummary().getComplianceScore(), retrievedReport.getSummary().getComplianceScore());
        assertEquals(generatedReport.getSummary().getRemediationTasksTotal(), retrievedReport.getSummary().getRemediationTasksTotal());
        assertEquals(generatedReport.getSummary().getComplianceGapsResolved(), retrievedReport.getSummary().getComplianceGapsResolved());

        // Clean up test report to maintain idempotency
        reportRepository.deleteById(generatedReport.getId());
    }
}
