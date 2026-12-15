package com.sentinelai.backend.compliance;

import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.compliance.dto.request.CreateControlRequest;
import com.sentinelai.backend.compliance.dto.request.EvaluateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import com.sentinelai.backend.compliance.model.ComplianceAssessment;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.ComplianceStatus;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceAssessmentRepository;
import com.sentinelai.backend.compliance.repository.ComplianceControlRepository;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.compliance.service.ComplianceAssessmentService;
import com.sentinelai.backend.compliance.service.ComplianceControlService;
import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;
import com.sentinelai.backend.governance.repository.PolicyRepository;
import com.sentinelai.backend.governance.service.PolicyService;
import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.ResolveRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.UpdateRemediationStatusRequest;
import com.sentinelai.backend.remediation.dto.request.VerifyRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.remediation.service.RemediationTaskService;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.repository.UserRepository;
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
class Phase23E2ERealMongoIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ComplianceAssessmentRepository assessmentRepository;

    @Autowired
    private ComplianceAssessmentService assessmentService;

    @Autowired
    private ComplianceControlRepository controlRepository;

    @Autowired
    private ComplianceControlService controlService;

    @Autowired
    private ComplianceGapRepository gapRepository;

    @Autowired
    private RemediationTaskRepository remediationTaskRepository;

    @Autowired
    private RemediationTaskService remediationTaskService;

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private PolicyService policyService;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Complete Phase 2.3 Closed-Loop E2E Workflow with Real MongoDB Documents")
    void testPhase23E2EClosedLoop() {
        // Step 0: Real MongoDB Environment Validation
        String dbName = mongoTemplate.getDb().getName();
        assertEquals("sentinelai_dev", dbName, "Database must be sentinelai_dev");

        String assessmentId = "6a99b5a352eef9655298e234";
        ComplianceAssessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new IllegalStateException("Assessment " + assessmentId + " not found"));
        assertEquals("Q3 2026 ISO27001 Comprehensive Audit", assessment.getName());
        assertEquals(ComplianceFramework.ISO27001, assessment.getFramework());

        // Resolve or create required users
        String adminUserId = "6a8d7a555cddad78e4b75e55"; // Admin Mukesh Babu
        String solverUserId = "6a9acef4dcc6f8d0f9b109f6"; // mukesh1234@gmail.com

        User complianceOfficer = userRepository.findByEmailLowerAndDeletedFalse("compliance.officer@sentinelai.com")
                .orElseGet(() -> {
                    User co = new User();
                    co.setName("Sentinel Compliance Officer");
                    co.setEmail("compliance.officer@sentinelai.com");
                    co.setRole(UserRole.COMPLIANCE_OFFICER);
                    co.setStatus(UserStatus.ACTIVE);
                    return userRepository.save(co);
                });
        String officerUserId = complianceOfficer.getId();

        // Idempotency: Clean up any prior test records for this assessment
        remediationTaskRepository.findAll().stream()
                .filter(t -> t.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP)
                .forEach(remediationTaskRepository::delete);

        gapRepository.findAll().stream()
                .filter(g -> assessmentId.equals(g.getAssessmentId()))
                .forEach(gapRepository::delete);

        controlRepository.findAll().stream()
                .filter(c -> assessmentId.equals(c.getAssessmentId()))
                .forEach(controlRepository::delete);

        // Verify initial state: 0 linked controls
        List<ComplianceControl> initialControls = controlRepository.findAllByDeletedFalseAndAssessmentId(assessmentId);
        assertEquals(0, initialControls.size(), "Initial controls count for assessment must be 0");

        // Step 1: Create genuine ISO 27001:2022 controls using official ComplianceControlService API
        // Control 1: A.5.1 (Policies for Information Security - Organizational)
        CreateControlRequest c1Req = new CreateControlRequest();
        c1Req.setAssessmentId(assessmentId);
        c1Req.setControlId("A.5.1");
        c1Req.setTitle("Policies for Information Security");
        c1Req.setDescription("Information security policy and topic-specific policies shall be defined, approved by management, published, communicated to and acknowledged by relevant personnel and relevant interested parties, and reviewed at planned intervals if significant changes occur.");
        c1Req.setFramework("ISO27001");
        c1Req.setCategory("Organizational Controls");
        c1Req.setWeight(1.0);
        c1Req.setStatus("NOT_IMPLEMENTED");
        c1Req.setOwner("CISO Office");

        ComplianceControlResponse c1Resp = controlService.create(c1Req);
        assertNotNull(c1Resp);
        assertNotNull(c1Resp.getId());
        String c1EntityId = c1Resp.getId();

        // Control 2: A.8.2 (Privileged Access Rights - Technological)
        CreateControlRequest c2Req = new CreateControlRequest();
        c2Req.setAssessmentId(assessmentId);
        c2Req.setControlId("A.8.2");
        c2Req.setTitle("Privileged Access Rights");
        c2Req.setDescription("The allocation and use of privileged access rights shall be restricted and managed.");
        c2Req.setFramework("ISO27001");
        c2Req.setCategory("Technological Controls");
        c2Req.setWeight(1.0);
        c2Req.setStatus("NOT_IMPLEMENTED");
        c2Req.setOwner("IAM Lead");

        ComplianceControlResponse c2Resp = controlService.create(c2Req);
        assertNotNull(c2Resp);
        String c2EntityId = c2Resp.getId();

        // Control 3: A.8.7 (Protection Against Malware - Technological - NOT_APPLICABLE to verify formula exclusion)
        CreateControlRequest c3Req = new CreateControlRequest();
        c3Req.setAssessmentId(assessmentId);
        c3Req.setControlId("A.8.7");
        c3Req.setTitle("Protection Against Malware");
        c3Req.setDescription("Protection against malware shall be implemented and supported by appropriate user awareness.");
        c3Req.setFramework("ISO27001");
        c3Req.setCategory("Technological Controls");
        c3Req.setWeight(1.0);
        c3Req.setStatus("NOT_APPLICABLE");
        c3Req.setOwner("SecOps Lead");

        ComplianceControlResponse c3Resp = controlService.create(c3Req);
        assertNotNull(c3Resp);

        // Step 2: Verify controls are actually persisted and have assessmentId = 6a99b5a352eef9655298e234
        List<ComplianceControl> linkedControls = controlRepository.findAllByDeletedFalseAndAssessmentId(assessmentId);
        assertEquals(3, linkedControls.size(), "Assessment must have 3 linked controls");
        for (ComplianceControl ctrl : linkedControls) {
            assertEquals(assessmentId, ctrl.getAssessmentId());
        }

        // Step 3: Verify initial assessment score recalculation formula
        // Formula: evaluated = 2 (A.5.1 and A.8.2; A.8.7 is NOT_APPLICABLE)
        // passed = 0, failed = 2, score = (0 / 2) * 100 = 0.0%
        ComplianceAssessmentResponse initialScoreResp = assessmentService.recalculateScore(assessmentId);
        assertEquals(2, initialScoreResp.getEvaluatedControlCount());
        assertEquals(0, initialScoreResp.getPassedControlCount());
        assertEquals(2, initialScoreResp.getFailedControlCount());
        assertEquals(0.0, initialScoreResp.getComplianceScore(), 0.001);
        assertEquals("non_compliant", initialScoreResp.getStatus());

        // Step 4: Evaluate Control A.5.1 as NOT_IMPLEMENTED -> generates real ComplianceGap
        EvaluateControlRequest evalReq = EvaluateControlRequest.builder()
                .status("NOT_IMPLEMENTED")
                .assessmentId(assessmentId)
                .notes("No formal written information security policy found during ISO 27001 audit.")
                .gapTitle("A.5.1 Information Security Policy Missing")
                .gapDescription("Audit revealed absence of executive-approved information security policy v2.4.")
                .gapSeverity("high")
                .remediationPlan("Draft, approve, and publish comprehensive information security policy.")
                .owner("CISO Office")
                .build();

        ComplianceControlResponse evaluatedCtrlResp = controlService.evaluate(c1EntityId, evalReq, adminUserId);
        assertEquals("not_implemented", evaluatedCtrlResp.getStatus());

        // Verify real ComplianceGap generated in MongoDB
        List<ComplianceGap> gaps = gapRepository.findByDeletedFalseAndAssessmentId(assessmentId);
        assertEquals(1, gaps.size(), "A real ComplianceGap must be generated in MongoDB");
        ComplianceGap generatedGap = gaps.get(0);
        assertEquals("A.5.1", generatedGap.getControlId());
        assertEquals(assessmentId, generatedGap.getAssessmentId());
        assertEquals(GapStatus.OPEN, generatedGap.getStatus());
        assertEquals("A.5.1 Information Security Policy Missing", generatedGap.getTitle());
        String gapId = generatedGap.getId();

        // Step 5: Create Remediation Task from the ComplianceGap assigned to Issue Solver
        CreateRemediationTaskRequest createTaskReq = CreateRemediationTaskRequest.builder()
                .sourceEntityType("COMPLIANCE_GAP")
                .sourceEntityId(gapId)
                .sourceEntityName(generatedGap.getTitle())
                .title("Remediate ISO 27001 A.5.1 Security Policy Gap")
                .description("Author and ratify executive security policy to close audit gap.")
                .priority("HIGH")
                .assigneeId(solverUserId)
                .build();

        RemediationTaskResponse taskResp = remediationTaskService.create(createTaskReq, adminUserId);
        assertNotNull(taskResp);
        assertEquals(RemediationStatus.ASSIGNED, taskResp.getStatus());
        String taskId = taskResp.getId();

        // Verify ComplianceGap reflects task link, assignee, and owner, but remains OPEN
        ComplianceGap gapAfterTask = gapRepository.findById(gapId).orElseThrow();
        assertEquals(taskResp.getTaskId(), gapAfterTask.getRemediationTaskId());
        assertEquals(solverUserId, gapAfterTask.getAssigneeId());
        assertEquals(GapStatus.OPEN, gapAfterTask.getStatus());

        // Step 6: Issue Solver starts work -> IN_PROGRESS
        UpdateRemediationStatusRequest inProgressReq = UpdateRemediationStatusRequest.builder()
                .status("IN_PROGRESS")
                .note("Commenced drafting security policy document.")
                .build();
        remediationTaskService.updateStatus(taskId, inProgressReq, solverUserId);

        RemediationTask taskInProgress = remediationTaskRepository.findById(taskId).orElseThrow();
        assertEquals(RemediationStatus.IN_PROGRESS, taskInProgress.getStatus());

        ComplianceGap gapInProgress = gapRepository.findById(gapId).orElseThrow();
        assertEquals(GapStatus.IN_PROGRESS, gapInProgress.getStatus());

        // Step 7: Issue Solver resolves task -> RESOLVED
        ResolveRemediationTaskRequest resolveReq = ResolveRemediationTaskRequest.builder()
                .resolutionSummary("Published Information Security Policy v2.4 with cryptographic standards.")
                .build();
        remediationTaskService.resolve(taskId, resolveReq, solverUserId);

        RemediationTask taskResolved = remediationTaskRepository.findById(taskId).orElseThrow();
        assertEquals(RemediationStatus.RESOLVED, taskResolved.getStatus());

        ComplianceGap gapResolvedAttempt = gapRepository.findById(gapId).orElseThrow();
        assertEquals("Published Information Security Policy v2.4 with cryptographic standards.",
                gapResolvedAttempt.getRemediation());

        // Verify control remains NOT_IMPLEMENTED pending verification approval
        ComplianceControl ctrlPendingVerification = controlRepository.findById(c1EntityId).orElseThrow();
        assertEquals(ControlStatus.NOT_IMPLEMENTED, ctrlPendingVerification.getStatus());

        // Step 8: Verification Rejection test (Directive 10)
        VerifyRemediationTaskRequest rejectReq = VerifyRemediationTaskRequest.builder()
                .approved(false)
                .verificationNotes("Policy document lacks mandatory cryptographic access control appendix.")
                .build();
        RemediationTaskResponse rejectResp = remediationTaskService.verify(taskId, rejectReq, officerUserId);
        assertEquals(RemediationStatus.IN_PROGRESS, rejectResp.getStatus());

        // Verify task and gap returned to IN_PROGRESS
        RemediationTask taskAfterReject = remediationTaskRepository.findById(taskId).orElseThrow();
        assertEquals(RemediationStatus.IN_PROGRESS, taskAfterReject.getStatus());

        ComplianceGap gapAfterReject = gapRepository.findById(gapId).orElseThrow();
        assertEquals(GapStatus.IN_PROGRESS, gapAfterReject.getStatus());

        // Verify control remains NOT_IMPLEMENTED and score does not incorrectly increase
        ComplianceControl ctrlAfterReject = controlRepository.findById(c1EntityId).orElseThrow();
        assertEquals(ControlStatus.NOT_IMPLEMENTED, ctrlAfterReject.getStatus());

        ComplianceAssessment assessmentAfterReject = assessmentRepository.findById(assessmentId).orElseThrow();
        assertEquals(0.0, assessmentAfterReject.getComplianceScore(), 0.001);

        // Step 9: Issue Solver resolves residual finding and submits again
        ResolveRemediationTaskRequest resolveAgainReq = ResolveRemediationTaskRequest.builder()
                .resolutionSummary("Appended Section 4.2 Cryptographic Controls and obtained CISO signature.")
                .build();
        remediationTaskService.resolve(taskId, resolveAgainReq, solverUserId);

        // Step 10: Compliance Officer verifies successfully: approved = true -> VERIFIED
        VerifyRemediationTaskRequest approveReq = VerifyRemediationTaskRequest.builder()
                .approved(true)
                .verificationNotes("Cryptographic appendix and CISO signature verified compliant with ISO 27001:2022.")
                .build();
        RemediationTaskResponse verifiedResp = remediationTaskService.verify(taskId, approveReq, officerUserId);
        assertEquals(RemediationStatus.VERIFIED, verifiedResp.getStatus());

        // Step 11: Compliance Officer closes task -> CLOSED
        // Triggers: Gap RESOLVED, Control IMPLEMENTED (score = 100.0), Assessment Score Recalculated
        RemediationTaskResponse closedResp = remediationTaskService.close(taskId, officerUserId);
        assertEquals(RemediationStatus.CLOSED, closedResp.getStatus());

        // Verify Gap is RESOLVED
        ComplianceGap gapFinal = gapRepository.findById(gapId).orElseThrow();
        assertEquals(GapStatus.RESOLVED, gapFinal.getStatus());

        // Verify Control is IMPLEMENTED with score 100.0
        ComplianceControl ctrlFinal = controlRepository.findById(c1EntityId).orElseThrow();
        assertEquals(ControlStatus.IMPLEMENTED, ctrlFinal.getStatus());
        assertEquals(100.0, ctrlFinal.getScore(), 0.001);

        // Verify Assessment Score Recalculated
        // evaluated = 2 (A.5.1, A.8.2)
        // passed = 1 (A.5.1)
        // failed = 1 (A.8.2)
        // score = (1 / 2) * 100 = 50.0%
        // status = PARTIAL
        ComplianceAssessment assessmentAfterClose = assessmentRepository.findById(assessmentId).orElseThrow();
        assertEquals(2, assessmentAfterClose.getEvaluatedControlCount());
        assertEquals(1, assessmentAfterClose.getPassedControlCount());
        assertEquals(1, assessmentAfterClose.getFailedControlCount());
        assertEquals(50.0, assessmentAfterClose.getComplianceScore(), 0.001);
        assertEquals(ComplianceStatus.PARTIAL, assessmentAfterClose.getStatus());

        // Step 12: Test Historical Resolved Gap Rule (Directive 12)
        // The historical RESOLVED gap for A.5.1 must NOT prevent A.5.1 from remaining IMPLEMENTED
        assertEquals(ControlStatus.IMPLEMENTED, ctrlFinal.getStatus());

        // Step 13: Policy Linkage Workflow
        Policy policy = new Policy();
        policy.setTitle("Enterprise Information Security Policy");
        policy.setStatus(PolicyStatus.ACTIVE);
        Policy savedPolicy = policyRepository.save(policy);

        policyService.linkControls(savedPolicy.getId(), List.of("A.5.1"));

        ComplianceControl ctrlWithPolicy = controlRepository.findById(c1EntityId).orElseThrow();
        assertEquals(savedPolicy.getId(), ctrlWithPolicy.getLinkedPolicyId());
        assertEquals("Enterprise Information Security Policy", ctrlWithPolicy.getLinkedPolicyTitle());

        // Step 14: Evaluate Control 2 (A.8.2) to IMPLEMENTED -> Assessment reaches 100% COMPLIANT
        EvaluateControlRequest evalC2Req = EvaluateControlRequest.builder()
                .status("IMPLEMENTED")
                .assessmentId(assessmentId)
                .notes("Privileged access rights managed via CyberArk PAM with quarterly access reviews.")
                .build();
        controlService.evaluate(c2EntityId, evalC2Req, adminUserId);

        ComplianceAssessment assessmentFinal = assessmentRepository.findById(assessmentId).orElseThrow();
        assertEquals(2, assessmentFinal.getEvaluatedControlCount());
        assertEquals(2, assessmentFinal.getPassedControlCount());
        assertEquals(0, assessmentFinal.getFailedControlCount());
        assertEquals(100.0, assessmentFinal.getComplianceScore(), 0.001);
        assertEquals(ComplianceStatus.COMPLIANT, assessmentFinal.getStatus());
        assertNotNull(assessmentFinal.getCompletedAt());
    }
}
