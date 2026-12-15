package com.sentinelai.backend.ioc;

import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import com.sentinelai.backend.ioc.model.IocInvestigationStatus;
import com.sentinelai.backend.ioc.model.IocType;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.ioc.repository.IocInvestigationRepository;
import com.sentinelai.backend.ioc.service.IocInvestigationService;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 2.5 Real MongoDB End-to-End Integration Test for SentinelAI Phishing & IOC Investigation.
 * Validates complete database persistence, deterministic risk evaluation, incident attachment,
 * and role-based authorization against real database sentinelai_dev.
 */
@SpringBootTest
@ActiveProfiles("dev")
class Phase25IocRealMongoIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private IocInvestigationService investigationService;

    @Autowired
    private IocInvestigationRepository investigationRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private UserRepository userRepository;

    private User realSolver;
    private User otherSolver;
    private User employeeUser;
    private Incident realIncident;
    private String testInvestigationId;

    @BeforeEach
    void setUp() {
        // Step 0: Real MongoDB Database Validation
        String dbName = mongoTemplate.getDb().getName();
        assertEquals("sentinelai_dev", dbName, "Database must be sentinelai_dev");

        // Load existing real solver
        realSolver = userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.ISSUE_SOLVER && !u.isDeleted())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No real ISSUE_SOLVER found in sentinelai_dev"));

        otherSolver = userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.ISSUE_SOLVER && !u.getId().equals(realSolver.getId()) && !u.isDeleted())
                .findFirst()
                .orElse(null);

        employeeUser = userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.EMPLOYEE && !u.isDeleted())
                .findFirst()
                .orElse(null);

        // Load or create a real incident assigned to realSolver
        realIncident = incidentRepository.findAll().stream()
                .filter(i -> !i.isDeleted() && realSolver.getId().equals(i.getAssigneeId()))
                .findFirst()
                .orElseGet(() -> {
                    Incident inc = new Incident();
                    inc.setTitle("Real Mongo IOC Investigation Verification Incident");
                    inc.setDescription("Controlled security incident for verifying Phishing & IOC workflow");
                    inc.setAssigneeId(realSolver.getId());
                    inc.setReporterId(realSolver.getId());
                    return incidentRepository.save(inc);
                });
    }

    @AfterEach
    void tearDown() {
        // Clean up only the specific test investigation created in this test run
        if (testInvestigationId != null) {
            investigationRepository.findByInvestigationIdAndDeletedFalse(testInvestigationId)
                    .ifPresent(investigationRepository::delete);
        }
    }

    @Test
    @DisplayName("Phase 2.5 Real Mongo E2E: Full IOC Investigation workflow, risk evaluation, and incident attachment")
    void testRealMongoIocInvestigationE2E() {
        String safeTestUrl = "https://example.com/login-verification-test";

        // 1. Submit IOC Investigation using assigned real solver
        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId(realIncident.getId())
                .iocValue(safeTestUrl)
                .iocType(IocType.URL)
                .solverNotes("Real MongoDB controlled test run")
                .visibility("private")
                .build();

        IocInvestigationResponse response = investigationService.createInvestigation(request, realSolver.getId());

        assertNotNull(response, "Investigation response must not be null");
        assertNotNull(response.getInvestigationId(), "Investigation ID must be generated");
        testInvestigationId = response.getInvestigationId();

        // 2. Verify status and deterministic risk assessment
        assertTrue(
                response.getStatus() == IocInvestigationStatus.COMPLETED ||
                        response.getStatus() == IocInvestigationStatus.PROVIDER_ERROR,
                "Status must be either COMPLETED or PROVIDER_ERROR"
        );
        assertNotNull(response.getRiskLevel(), "Risk level must be calculated");
        assertNotNull(response.getVerdict(), "Verdict must be calculated");

        // 3. Verify real MongoDB persistence in ioc_investigations collection
        IocInvestigation persisted = investigationRepository.findByInvestigationIdAndDeletedFalse(testInvestigationId)
                .orElse(null);

        assertNotNull(persisted, "Investigation must be persisted in sentinelai_dev.ioc_investigations");
        assertEquals(realIncident.getId(), persisted.getIncidentId());
        assertEquals(realSolver.getId(), persisted.getSubmittedByUserId());
        assertEquals(realSolver.getId(), persisted.getInvestigatorUserId());
        assertEquals(safeTestUrl, persisted.getIocValue());
        assertNotNull(persisted.getNormalizedIocValue());

        // 4. Verify incident attachment in real MongoDB
        Incident updatedIncident = incidentRepository.findById(realIncident.getId()).orElse(null);
        assertNotNull(updatedIncident);
        assertNotNull(updatedIncident.getIocIndicators());
        assertTrue(updatedIncident.getIocIndicators().contains(safeTestUrl),
                "Incident IOC indicators must contain the submitted test URL");

        assertNotNull(updatedIncident.getTimeline(), "Incident timeline must contain investigation event");
        boolean hasTimelineEvent = updatedIncident.getTimeline().stream()
                .anyMatch(t -> t.getTitle() != null && t.getTitle().contains("IOC Investigation"));
        assertTrue(hasTimelineEvent, "Incident timeline must record IOC investigation completion");

        // 5. Query GET /api/v1/ioc/investigations/{id} via service
        IocInvestigationResponse retrieved = investigationService.getInvestigationById(testInvestigationId, realSolver.getId());
        assertNotNull(retrieved);
        assertEquals(testInvestigationId, retrieved.getInvestigationId());
        assertEquals(persisted.getVerdict(), retrieved.getVerdict());

        // 6. Query GET /api/v1/ioc/investigations/incident/{incidentId}
        List<IocInvestigationResponse> list = investigationService.getInvestigationsByIncidentId(realIncident.getId(), realSolver.getId());
        assertFalse(list.isEmpty());
        assertTrue(list.stream().anyMatch(i -> i.getInvestigationId().equals(testInvestigationId)));

        // 7. Security Authorization Verification:
        // Unauthorized solver (not assigned to this incident) must be rejected with ForbiddenException (HTTP 403)
        if (otherSolver != null) {
            assertThrows(ForbiddenException.class, () ->
                    investigationService.createInvestigation(request, otherSolver.getId())
            );
            assertThrows(ForbiddenException.class, () ->
                    investigationService.getInvestigationById(testInvestigationId, otherSolver.getId())
            );
        }

        // Unauthorized employee must be rejected with ForbiddenException (HTTP 403)
        if (employeeUser != null) {
            assertThrows(ForbiddenException.class, () ->
                    investigationService.createInvestigation(request, employeeUser.getId())
            );
            assertThrows(ForbiddenException.class, () ->
                    investigationService.getInvestigationById(testInvestigationId, employeeUser.getId())
            );
        }
    }
}
