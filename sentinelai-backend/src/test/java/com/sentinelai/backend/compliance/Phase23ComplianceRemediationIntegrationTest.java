package com.sentinelai.backend.compliance;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ConflictException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.dto.request.CreateGapRequest;
import com.sentinelai.backend.compliance.dto.request.EvaluateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse;
import com.sentinelai.backend.compliance.mapper.ComplianceControlMapper;
import com.sentinelai.backend.compliance.model.ComplianceAssessment;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.ComplianceStatus;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceAssessmentRepository;
import com.sentinelai.backend.compliance.repository.ComplianceControlRepository;
import com.sentinelai.backend.compliance.repository.ComplianceFrameworkAuditRepository;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.compliance.service.ComplianceAssessmentServiceImpl;
import com.sentinelai.backend.compliance.service.ComplianceControlServiceImpl;
import com.sentinelai.backend.compliance.service.ComplianceGapService;
import com.sentinelai.backend.governance.mapper.PolicyMapper;
import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;
import com.sentinelai.backend.governance.repository.PolicyRepository;
import com.sentinelai.backend.governance.service.PolicyServiceImpl;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.ResolveRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.UpdateRemediationStatusRequest;
import com.sentinelai.backend.remediation.dto.request.VerifyRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.mapper.RemediationTaskMapper;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.remediation.service.RemediationTaskServiceImpl;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import com.sentinelai.backend.asset.service.AssetService;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import com.sentinelai.backend.risk.repository.RiskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class Phase23ComplianceRemediationIntegrationTest {

    @Mock
    private ComplianceAssessmentRepository assessmentRepository;
    @Mock
    private ComplianceFrameworkAuditRepository frameworkAuditRepository;
    @Mock
    private ComplianceControlRepository controlRepository;
    @Mock
    private ComplianceGapRepository gapRepository;
    @Mock
    private ComplianceControlMapper controlMapper;
    @Mock
    private SequenceGeneratorService sequenceGeneratorService;
    @Mock
    private ComplianceGapService gapService;
    @Mock
    private PolicyRepository policyRepository;
    @Mock
    private PolicyMapper policyMapper;

    @Mock
    private RemediationTaskRepository remediationTaskRepository;
    @Mock
    private RemediationTaskMapper remediationTaskMapper;
    @Mock
    private UserService userService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private VulnerabilityRepository vulnerabilityRepository;
    @Mock
    private RiskRepository riskRepository;
    @Mock
    private AssetService assetService;
    @Mock
    private com.sentinelai.backend.user.repository.UserRepository userRepository;

    @InjectMocks
    private ComplianceAssessmentServiceImpl assessmentService;

    @InjectMocks
    private ComplianceControlServiceImpl complianceControlService;

    @InjectMocks
    private PolicyServiceImpl policyService;

    @InjectMocks
    private RemediationTaskServiceImpl remediationTaskService;

    private User admin;
    private User complianceOfficer;
    private User solver;
    private ComplianceAssessment testAssessment;
    private ComplianceControl testControl;
    private ComplianceGap testGap;
    private RemediationTask testTask;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId("admin-1");
        admin.setName("Admin User");
        admin.setEmail("admin@sentinelai.com");
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);

        complianceOfficer = new User();
        complianceOfficer.setId("co-1");
        complianceOfficer.setName("Compliance Officer");
        complianceOfficer.setEmail("officer@sentinelai.com");
        complianceOfficer.setRole(UserRole.COMPLIANCE_OFFICER);
        complianceOfficer.setStatus(UserStatus.ACTIVE);

        solver = new User();
        solver.setId("solver-1");
        solver.setName("Mukesh Solver");
        solver.setEmail("solver@sentinelai.com");
        solver.setRole(UserRole.ISSUE_SOLVER);
        solver.setStatus(UserStatus.ACTIVE);

        testAssessment = ComplianceAssessment.builder()
                .name("Q3 2026 ISO27001 Comprehensive Audit")
                .framework(ComplianceFramework.ISO27001)
                .status(ComplianceStatus.IN_PROGRESS)
                .evaluatedControlCount(0)
                .passedControlCount(0)
                .failedControlCount(0)
                .identifiedGapCount(0)
                .complianceScore(0.0)
                .build();
        testAssessment.setId("6a99b5a352eef9655298e234");

        testControl = new ComplianceControl();
        testControl.setId("CTRL-0001");
        testControl.setControlId("A.5.1");
        testControl.setTitle("Policies for Information Security");
        testControl.setFramework(ComplianceFramework.ISO27001);
        testControl.setAssessmentId("6a99b5a352eef9655298e234");
        testControl.setStatus(ControlStatus.NOT_IMPLEMENTED);
        testControl.setScore(0.0);
        testControl.setGaps(new ArrayList<>());

        testGap = new ComplianceGap();
        testGap.setId("GAP-0001");
        testGap.setAssessmentId("6a99b5a352eef9655298e234");
        testGap.setControlId("A.5.1");
        testGap.setTitle("Information Security Policy Not Implemented");
        testGap.setFramework(ComplianceFramework.ISO27001);
        testGap.setSeverity(GapSeverity.HIGH);
        testGap.setStatus(GapStatus.OPEN);

        testTask = RemediationTask.builder()
                .taskId("REM-2026-0005")
                .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                .sourceEntityId("GAP-0001")
                .sourceEntityName("Information Security Policy Not Implemented")
                .title("Fix Security Policy")
                .description("Remediate gap")
                .priority(RemediationPriority.HIGH)
                .status(RemediationStatus.ASSIGNED)
                .assigneeId("solver-1")
                .timeline(new ArrayList<>())
                .build();
        testTask.setId("task-1");

        when(userService.findById("admin-1")).thenReturn(admin);
        when(userService.findById("co-1")).thenReturn(complianceOfficer);
        when(userService.findById("solver-1")).thenReturn(solver);

        complianceControlService = new ComplianceControlServiceImpl(
                controlRepository,
                controlMapper,
                sequenceGeneratorService,
                gapService,
                assessmentService
        );

        remediationTaskService = new RemediationTaskServiceImpl(
                remediationTaskRepository,
                remediationTaskMapper,
                userService,
                sequenceGeneratorService,
                notificationService,
                vulnerabilityRepository,
                riskRepository,
                gapRepository,
                assetService,
                userRepository,
                controlRepository,
                assessmentService
        );
    }

    @Nested
    @DisplayName("1. Assessment-Control-Gap Evaluation & Relationship")
    class AssessmentControlEvaluationTests {

        @Test
        @DisplayName("Failed control evaluation creates real ComplianceGap and recalculates assessment score")
        void testFailedControlEvaluationCreatesGap() {
            when(controlRepository.findByIdAndDeletedFalse("CTRL-0001")).thenReturn(Optional.of(testControl));
            when(controlRepository.save(any(ComplianceControl.class))).thenAnswer(i -> i.getArgument(0));
            when(controlMapper.toResponse(any())).thenReturn(ComplianceControlResponse.builder()
                    .id("CTRL-0001")
                    .controlId("A.5.1")
                    .status("not_implemented")
                    .build());

            ComplianceGapResponse createdGapRes = ComplianceGapResponse.builder()
                    .id("GAP-0001")
                    .title("Non-compliant control: A.5.1")
                    .controlId("A.5.1")
                    .build();
            when(gapService.create(any(CreateGapRequest.class))).thenReturn(createdGapRes);

            EvaluateControlRequest evalReq = EvaluateControlRequest.builder()
                    .status("NOT_IMPLEMENTED")
                    .assessmentId("6a99b5a352eef9655298e234")
                    .notes("Control failed audit")
                    .gapTitle("Missing Policy Document")
                    .gapSeverity("high")
                    .build();

            ComplianceControlResponse resp = complianceControlService.evaluate("CTRL-0001", evalReq, "admin-1");

            assertNotNull(resp);
            verify(gapService, times(1)).create(any(CreateGapRequest.class));
            verify(controlRepository, times(1)).save(testControl);
            assertEquals(ControlStatus.NOT_IMPLEMENTED, testControl.getStatus());
            assertEquals(0.0, testControl.getScore());
        }

        @Test
        @DisplayName("Compliance score calculation strictly follows: (passed / evaluated) * 100")
        void testScoreCalculationFormula() {
            when(assessmentRepository.findById("6a99b5a352eef9655298e234")).thenReturn(Optional.of(testAssessment));
            when(assessmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            ComplianceControl c1 = new ComplianceControl();
            c1.setStatus(ControlStatus.IMPLEMENTED);
            ComplianceControl c2 = new ComplianceControl();
            c2.setStatus(ControlStatus.IMPLEMENTED);
            ComplianceControl c3 = new ComplianceControl();
            c3.setStatus(ControlStatus.NOT_IMPLEMENTED);
            ComplianceControl c4 = new ComplianceControl();
            c4.setStatus(ControlStatus.NOT_APPLICABLE);

            when(controlRepository.findAllByDeletedFalseAndAssessmentId("6a99b5a352eef9655298e234"))
                    .thenReturn(List.of(c1, c2, c3, c4));
            when(gapRepository.countByDeletedFalseAndAssessmentId("6a99b5a352eef9655298e234")).thenReturn(1L);

            ComplianceAssessmentResponse res = assessmentService.recalculateScore("6a99b5a352eef9655298e234");

            assertEquals(3, res.getEvaluatedControlCount());
            assertEquals(2, res.getPassedControlCount());
            assertEquals(1, res.getFailedControlCount());
            assertEquals(1, res.getIdentifiedGapCount());
            assertEquals(200.0 / 3.0, res.getComplianceScore(), 0.001);
            assertEquals("partial", res.getStatus());
        }

        @Test
        @DisplayName("Safe score calculation: 0 evaluated controls yields 0 score")
        void testZeroEvaluatedControlsYieldsZeroScore() {
            when(assessmentRepository.findById("6a99b5a352eef9655298e234")).thenReturn(Optional.of(testAssessment));
            when(assessmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(controlRepository.findAllByDeletedFalseAndAssessmentId("6a99b5a352eef9655298e234"))
                    .thenReturn(List.of());
            when(gapRepository.countByDeletedFalseAndAssessmentId("6a99b5a352eef9655298e234")).thenReturn(0L);

            ComplianceAssessmentResponse res = assessmentService.recalculateScore("6a99b5a352eef9655298e234");
            assertEquals(0, res.getEvaluatedControlCount());
            assertEquals(0.0, res.getComplianceScore());
        }
    }

    @Nested
    @DisplayName("2. RemediationTask Synchronization & Issue Solver Lifecycle")
    class RemediationTaskSyncTests {

        @Test
        @DisplayName("Create task from ComplianceGap: links assignee and taskId, gap remains OPEN")
        void testCreateRemediationTaskFromGap() {
            when(gapRepository.existsById("GAP-0001")).thenReturn(true);
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    eq(RemediationSourceType.COMPLIANCE_GAP), eq("GAP-0001"), eq(RemediationStatus.CLOSED)))
                    .thenReturn(Optional.empty());

            when(sequenceGeneratorService.nextFormattedId(any(), any())).thenReturn("REM-2026-0005");
            when(remediationTaskMapper.toEntity(any())).thenReturn(testTask);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(i -> i.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any())).thenReturn(RemediationTaskResponse.builder()
                    .id("task-1")
                    .taskId("REM-2026-0005")
                    .status(RemediationStatus.ASSIGNED)
                    .build());

            CreateRemediationTaskRequest req = CreateRemediationTaskRequest.builder()
                    .title("Fix Security Policy")
                    .description("Remediate gap")
                    .sourceEntityType("COMPLIANCE_GAP")
                    .sourceEntityId("GAP-0001")
                    .sourceEntityName("Information Security Policy Not Implemented")
                    .assigneeId("solver-1")
                    .priority("HIGH")
                    .build();

            RemediationTaskResponse taskResp = remediationTaskService.create(req, "admin-1");

            assertNotNull(taskResp);
            assertEquals("REM-2026-0005", testGap.getRemediationTaskId());
            assertEquals("solver-1", testGap.getAssigneeId());
            assertEquals("Mukesh Solver", testGap.getOwner());
            assertEquals(GapStatus.OPEN, testGap.getStatus());
            verify(gapRepository, times(1)).save(testGap);
            verify(notificationService, times(1)).createNotification(
                    eq("solver-1"), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Duplicate active remediation task on same ComplianceGap is rejected with ConflictException")
        void testDuplicateRemediationTaskRejected() {
            when(gapRepository.existsById("GAP-0001")).thenReturn(true);
            RemediationTask existing = RemediationTask.builder()
                    .taskId("REM-2026-0001")
                    .status(RemediationStatus.IN_PROGRESS)
                    .build();
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    eq(RemediationSourceType.COMPLIANCE_GAP), eq("GAP-0001"), eq(RemediationStatus.CLOSED)))
                    .thenReturn(Optional.of(existing));

            CreateRemediationTaskRequest req = CreateRemediationTaskRequest.builder()
                    .title("Fix Security Policy Duplicate")
                    .sourceEntityType("COMPLIANCE_GAP")
                    .sourceEntityId("GAP-0001")
                    .assigneeId("solver-1")
                    .build();

            assertThrows(ConflictException.class, () -> remediationTaskService.create(req, "admin-1"));
        }

        @Test
        @DisplayName("Invalid ComplianceGap ID is rejected with ResourceNotFoundException")
        void testInvalidGapIdRejected() {
            when(gapRepository.existsById("INVALID-GAP")).thenReturn(false);

            CreateRemediationTaskRequest req = CreateRemediationTaskRequest.builder()
                    .title("Fix Security Policy")
                    .sourceEntityType("COMPLIANCE_GAP")
                    .sourceEntityId("INVALID-GAP")
                    .assigneeId("solver-1")
                    .build();

            assertThrows(ResourceNotFoundException.class, () -> remediationTaskService.create(req, "admin-1"));
        }

        @Test
        @DisplayName("Task IN_PROGRESS synchronizes ComplianceGap to IN_PROGRESS")
        void testTaskInProgressSynchronizesGap() {
            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .sourceEntityId("GAP-0001")
                    .status(RemediationStatus.ASSIGNED)
                    .assigneeId("solver-1")
                    .timeline(new ArrayList<>())
                    .build();
            task.setId("task-1");

            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));
            when(remediationTaskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));

            UpdateRemediationStatusRequest req = new UpdateRemediationStatusRequest();
            req.setStatus("IN_PROGRESS");
            req.setNote("Starting remediation work");

            remediationTaskService.updateStatus("task-1", req, "solver-1");

            assertEquals(RemediationStatus.IN_PROGRESS, task.getStatus());
            assertEquals(GapStatus.IN_PROGRESS, testGap.getStatus());
            verify(gapRepository, times(1)).save(testGap);
        }

        @Test
        @DisplayName("Task RESOLVED records resolution, control remains failed/non-compliant pending verification")
        void testTaskResolvedKeepsControlNonCompliant() {
            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .sourceEntityId("GAP-0001")
                    .status(RemediationStatus.IN_PROGRESS)
                    .assigneeId("solver-1")
                    .timeline(new ArrayList<>())
                    .build();
            task.setId("task-1");

            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));
            when(remediationTaskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));

            ResolveRemediationTaskRequest req = new ResolveRemediationTaskRequest();
            req.setResolutionSummary("Security policy drafted and uploaded to evidence portal.");

            remediationTaskService.resolve("task-1", req, "solver-1");

            assertEquals(RemediationStatus.RESOLVED, task.getStatus());
            assertEquals("Security policy drafted and uploaded to evidence portal.", testGap.getRemediation());
            assertEquals(ControlStatus.NOT_IMPLEMENTED, testControl.getStatus());
        }

        @Test
        @DisplayName("Verification rejection returns task and gap to IN_PROGRESS, control remains NOT_IMPLEMENTED")
        void testVerificationRejectionWorkflow() {
            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .sourceEntityId("GAP-0001")
                    .status(RemediationStatus.RESOLVED)
                    .assigneeId("solver-1")
                    .timeline(new ArrayList<>())
                    .build();
            task.setId("task-1");

            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));
            when(remediationTaskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));

            VerifyRemediationTaskRequest req = new VerifyRemediationTaskRequest();
            req.setApproved(false);
            req.setVerificationNotes("Policy document lacks cryptographic standard section.");

            remediationTaskService.verify("task-1", req, "co-1");

            assertEquals(RemediationStatus.IN_PROGRESS, task.getStatus());
            assertEquals(GapStatus.IN_PROGRESS, testGap.getStatus());
            assertEquals(ControlStatus.NOT_IMPLEMENTED, testControl.getStatus());
        }

        @Test
        @DisplayName("Task VERIFIED then CLOSED by COMPLIANCE_OFFICER: closes gap, marks control IMPLEMENTED, recalculates score")
        void testVerifiedAndClosedByComplianceOfficer() {
            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .sourceEntityId("GAP-0001")
                    .status(RemediationStatus.RESOLVED)
                    .assigneeId("solver-1")
                    .timeline(new ArrayList<>())
                    .build();
            task.setId("task-1");

            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));
            when(remediationTaskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));
            when(controlRepository.findByIdAndDeletedFalse("A.5.1")).thenReturn(Optional.of(testControl));
            when(controlRepository.findByControlIdAndDeletedFalse("A.5.1")).thenReturn(Optional.of(testControl));
            when(gapRepository.countByDeletedFalseAndControlIdAndStatusNot("A.5.1", GapStatus.RESOLVED)).thenReturn(0L);
            when(assessmentRepository.findById("6a99b5a352eef9655298e234")).thenReturn(Optional.of(testAssessment));
            when(assessmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(controlRepository.findAllByDeletedFalseAndAssessmentId("6a99b5a352eef9655298e234")).thenReturn(List.of(testControl));

            VerifyRemediationTaskRequest verifyReq = new VerifyRemediationTaskRequest();
            verifyReq.setApproved(true);
            verifyReq.setVerificationNotes("Verified compliant with ISO27001 standard.");

            remediationTaskService.verify("task-1", verifyReq, "co-1");
            assertEquals(RemediationStatus.VERIFIED, task.getStatus());

            remediationTaskService.close("task-1", "co-1");

            assertEquals(RemediationStatus.CLOSED, task.getStatus());
            assertEquals(GapStatus.RESOLVED, testGap.getStatus());
            assertEquals(ControlStatus.IMPLEMENTED, testControl.getStatus());
            assertEquals(100.0, testControl.getScore());
            verify(controlRepository, times(1)).save(testControl);
            verify(assessmentRepository, atLeastOnce()).findById("6a99b5a352eef9655298e234");
        }

        @Test
        @DisplayName("Historical CLOSED/RESOLVED gap does NOT prevent control from becoming IMPLEMENTED")
        void testHistoricalResolvedGapDoesNotBlockImplementation() {
            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .sourceEntityId("GAP-0001")
                    .status(RemediationStatus.VERIFIED)
                    .assigneeId("solver-1")
                    .timeline(new ArrayList<>())
                    .build();
            task.setId("task-1");

            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));
            when(remediationTaskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
            when(gapRepository.findByIdAndDeletedFalse("GAP-0001")).thenReturn(Optional.of(testGap));
            when(controlRepository.findByControlIdAndDeletedFalse("A.5.1")).thenReturn(Optional.of(testControl));
            when(gapRepository.countByDeletedFalseAndControlIdAndStatusNot("A.5.1", GapStatus.RESOLVED)).thenReturn(0L);

            remediationTaskService.close("task-1", "admin-1");

            assertEquals(ControlStatus.IMPLEMENTED, testControl.getStatus());
            assertEquals(100.0, testControl.getScore());
        }
    }

    @Nested
    @DisplayName("3. Policy-Control Linkage & Authorization")
    class PolicyControlLinkageTests {

        @Test
        @DisplayName("Policy links controls and synchronizes linkedPolicyId bidirectionally")
        void testPolicyLinksControls() {
            Policy policy = new Policy();
            policy.setId("POL-0001");
            policy.setTitle("Information Security Policy");
            policy.setStatus(PolicyStatus.DRAFT);

            when(policyRepository.findByIdAndDeletedFalse("POL-0001")).thenReturn(Optional.of(policy));
            when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArgument(0));
            when(controlRepository.findByControlIdAndDeletedFalse("A.5.1")).thenReturn(Optional.of(testControl));
            when(policyMapper.toResponse(any())).thenReturn(null);

            policyService.linkControls("POL-0001", List.of("A.5.1"));

            assertEquals("POL-0001", testControl.getLinkedPolicyId());
            assertEquals("Information Security Policy", testControl.getLinkedPolicyTitle());
            verify(controlRepository, times(1)).save(testControl);
            verify(policyRepository, times(1)).save(policy);
            assertTrue(policy.getLinkedControlIds().contains("A.5.1"));
            assertTrue(policy.getLinkedFrameworks().contains(ComplianceFramework.ISO27001));
        }

        @Test
        @DisplayName("Employee cannot close remediation tasks")
        void testEmployeeCannotCloseRemediationTask() {
            User employee = new User();
            employee.setId("emp-1");
            employee.setRole(UserRole.EMPLOYEE);
            employee.setStatus(UserStatus.ACTIVE);
            when(userService.findById("emp-1")).thenReturn(employee);

            RemediationTask task = RemediationTask.builder()
                    .taskId("REM-2026-0005")
                    .status(RemediationStatus.VERIFIED)
                    .sourceEntityType(RemediationSourceType.COMPLIANCE_GAP)
                    .build();
            task.setId("task-1");
            when(remediationTaskRepository.findById("task-1")).thenReturn(Optional.of(task));

            assertThrows(ForbiddenException.class, () -> remediationTaskService.close("task-1", "emp-1"));
        }
    }
}
