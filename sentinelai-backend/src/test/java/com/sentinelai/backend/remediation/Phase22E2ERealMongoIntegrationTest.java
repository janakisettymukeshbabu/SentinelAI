package com.sentinelai.backend.remediation;

import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.repository.AssetRepository;
import com.sentinelai.backend.asset.service.AssetService;
import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.ResolveRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.UpdateRemediationStatusRequest;
import com.sentinelai.backend.remediation.dto.request.VerifyRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.remediation.service.RemediationTaskService;
import com.sentinelai.backend.vulnerability.dto.request.UpdateVulnerabilityRequest;
import com.sentinelai.backend.vulnerability.model.Vulnerability;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import com.sentinelai.backend.vulnerability.service.VulnerabilityService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class Phase22E2ERealMongoIntegrationTest {

    @Autowired
    private VulnerabilityRepository vulnerabilityRepository;

    @Autowired
    private VulnerabilityService vulnerabilityService;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private AssetService assetService;

    @Autowired
    private RemediationTaskRepository remediationTaskRepository;

    @Autowired
    private RemediationTaskService remediationTaskService;

    @Test
    @DisplayName("Complete Phase 2.2 Closed-Loop E2E Workflow with Real MongoDB Documents")
    void testPhase22E2EClosedLoop() {
        String vulnId = "VULN-2026-0001";
        String assetId = "6a99b5e452eef9655298e240"; // Customer Banking Portal
        String adminUserId = "6a8d7a555cddad78e4b75e55"; // Admin Mukesh Babu
        String solverUserId = "6a9acef4dcc6f8d0f9b109f6"; // mukesh1234@gmail.com

        // Ensure clean baseline state before test execution
        Vulnerability vuln = vulnerabilityRepository.findById(vulnId)
                .orElseThrow(() -> new IllegalStateException("Vulnerability " + vulnId + " not found"));
        vuln.setStatus(VulnerabilityStatus.OPEN);
        vuln.setPrimaryAssetId(null);
        vuln.setRemediatedAt(null);
        vulnerabilityRepository.save(vuln);
        assetService.reconcileCounters();

        // Remove any existing tasks from prior test runs for this test vulnerability
        remediationTaskRepository.findAll().stream()
                .filter(t -> vulnId.equals(t.getSourceEntityId()))
                .forEach(remediationTaskRepository::delete);

        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new IllegalStateException("Asset " + assetId + " not found"));
        int initialAssetVulns = asset.getVulnerabilities();
        assertEquals(0, initialAssetVulns);

        // 1. Link Vulnerability to Customer Banking Portal
        UpdateVulnerabilityRequest linkReq = new UpdateVulnerabilityRequest();
        linkReq.setPrimaryAssetId(assetId);
        vulnerabilityService.update(vulnId, linkReq);

        Vulnerability linkedVuln = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(assetId, linkedVuln.getPrimaryAssetId());

        Asset assetAfterLink = assetRepository.findById(assetId).orElseThrow();
        assertEquals(initialAssetVulns + 1, assetAfterLink.getVulnerabilities());

        // 2. Create Remediation Task assigned to Issue Solver (Directive 5)
        CreateRemediationTaskRequest createReq = CreateRemediationTaskRequest.builder()
                .sourceEntityType("VULNERABILITY")
                .sourceEntityId(vulnId)
                .title("Phase 2.2 Fix SQL Injection in Auth Service")
                .priority("CRITICAL")
                .assigneeId(solverUserId)
                .description("Sanitize inputs using prepared statements")
                .build();

        RemediationTaskResponse taskResp = remediationTaskService.create(createReq, adminUserId);
        assertNotNull(taskResp);
        assertNotNull(taskResp.getId());
        String taskId = taskResp.getId();

        // Verify Directive 5: Task is ASSIGNED, primaryAssetId is linked, but Vulnerability status remains OPEN
        assertEquals(RemediationStatus.ASSIGNED, taskResp.getStatus());
        assertEquals(assetId, taskResp.getPrimaryAssetId());

        Vulnerability vulnAfterAssign = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(VulnerabilityStatus.OPEN, vulnAfterAssign.getStatus());
        assertNotNull(vulnAfterAssign.getRemediation());
        assertEquals("mukesh", vulnAfterAssign.getRemediation().getAssignedTo());

        // 3. Issue Solver starts work: IN_PROGRESS (Directive 6)
        UpdateRemediationStatusRequest startReq = UpdateRemediationStatusRequest.builder()
                .status("IN_PROGRESS")
                .build();
        remediationTaskService.updateStatus(taskId, startReq, solverUserId);

        Vulnerability vulnInProgress = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(VulnerabilityStatus.IN_REMEDIATION, vulnInProgress.getStatus());
        assertEquals(com.sentinelai.backend.vulnerability.model.RemediationStatus.IN_PROGRESS,
                vulnInProgress.getRemediation().getStatus());

        // 4. Issue Solver resolves task: RESOLVED
        ResolveRemediationTaskRequest resolveReq = ResolveRemediationTaskRequest.builder()
                .resolutionSummary("Migrated auth queries to Spring Data JPA parameterized repository methods.")
                .build();
        remediationTaskService.resolve(taskId, resolveReq, solverUserId);

        Vulnerability vulnResolved = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(VulnerabilityStatus.IN_REMEDIATION, vulnResolved.getStatus());
        assertEquals(com.sentinelai.backend.vulnerability.model.RemediationStatus.COMPLETED,
                vulnResolved.getRemediation().getStatus());

        // 5. Admin verification rejection: approved = false (Directive 10)
        VerifyRemediationTaskRequest rejectReq = VerifyRemediationTaskRequest.builder()
                .approved(false)
                .verificationNotes("DAST scan detected residual blind SQL injection on /auth/refresh endpoint.")
                .build();
        RemediationTaskResponse rejectedResp = remediationTaskService.verify(taskId, rejectReq, adminUserId);
        assertEquals(RemediationStatus.IN_PROGRESS, rejectedResp.getStatus());

        Vulnerability vulnAfterReject = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(VulnerabilityStatus.IN_REMEDIATION, vulnAfterReject.getStatus());
        assertEquals(com.sentinelai.backend.vulnerability.model.RemediationStatus.IN_PROGRESS,
                vulnAfterReject.getRemediation().getStatus());

        // 6. Issue Solver fixes residual issue and resolves again
        ResolveRemediationTaskRequest resolveAgainReq = ResolveRemediationTaskRequest.builder()
                .resolutionSummary("Fixed refresh token repository query and added integration test.")
                .build();
        remediationTaskService.resolve(taskId, resolveAgainReq, solverUserId);

        // 7. Admin verifies successfully: approved = true
        VerifyRemediationTaskRequest approveReq = VerifyRemediationTaskRequest.builder()
                .approved(true)
                .verificationNotes("DAST and SAST scans clean. Vulnerability fix confirmed.")
                .build();
        RemediationTaskResponse verifiedResp = remediationTaskService.verify(taskId, approveReq, adminUserId);
        assertEquals(RemediationStatus.VERIFIED, verifiedResp.getStatus());

        // 8. Admin closes task: CLOSED (Directive 7, 8, 3)
        RemediationTaskResponse closedResp = remediationTaskService.close(taskId, adminUserId);
        assertEquals(RemediationStatus.CLOSED, closedResp.getStatus());

        // Verify Directive 7: Vulnerability is REMEDIATED with remediatedAt
        Vulnerability vulnClosed = vulnerabilityRepository.findById(vulnId).orElseThrow();
        assertEquals(VulnerabilityStatus.REMEDIATED, vulnClosed.getStatus());
        assertNotNull(vulnClosed.getRemediatedAt());
        assertEquals(com.sentinelai.backend.vulnerability.model.RemediationStatus.COMPLETED,
                vulnClosed.getRemediation().getStatus());

        // Verify Directive 3: Asset active vulnerability counter decremented back
        Asset assetFinal = assetRepository.findById(assetId).orElseThrow();
        assertEquals(initialAssetVulns, assetFinal.getVulnerabilities());

        // Verify Directive 9: Reappearing vulnerability can create a new task since active task is now CLOSED
        CreateRemediationTaskRequest newTaskReq = CreateRemediationTaskRequest.builder()
                .sourceEntityType("VULNERABILITY")
                .sourceEntityId(vulnId)
                .title("Reopened SQL Injection Fix")
                .priority("HIGH")
                .assigneeId(solverUserId)
                .build();

        assertDoesNotThrow(() -> {
            RemediationTaskResponse newTask = remediationTaskService.create(newTaskReq, adminUserId);
            assertNotNull(newTask.getId());
            assertNotEquals(taskId, newTask.getId());
        });
    }
}
