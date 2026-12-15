package com.sentinelai.backend.remediation.service;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ConflictException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import com.sentinelai.backend.notification.model.NotificationType;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.RemediationTaskFilterRequest;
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
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RemediationTaskServiceImplTest {

    @Mock
    private RemediationTaskRepository remediationTaskRepository;

    @Mock
    private RemediationTaskMapper remediationTaskMapper;

    @Mock
    private UserService userService;

    @Mock
    private SequenceGeneratorService sequenceGeneratorService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private VulnerabilityRepository vulnerabilityRepository;

    @Mock
    private RiskRepository riskRepository;

    @Mock
    private ComplianceGapRepository complianceGapRepository;

    @Mock
    private com.sentinelai.backend.user.repository.UserRepository userRepository;

    @InjectMocks
    private RemediationTaskServiceImpl remediationTaskService;

    private User admin;
    private User securityAnalyst;
    private User employee;
    private User solverA;
    private User solverB;
    private User inactiveSolver;
    private RemediationTask task;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId("admin-1");
        admin.setName("Admin User");
        admin.setEmail("admin@sentinelai.com");
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);

        securityAnalyst = new User();
        securityAnalyst.setId("analyst-1");
        securityAnalyst.setName("Security Analyst");
        securityAnalyst.setEmail("analyst@sentinelai.com");
        securityAnalyst.setRole(UserRole.SECURITY_ANALYST);
        securityAnalyst.setStatus(UserStatus.ACTIVE);

        employee = new User();
        employee.setId("emp-1");
        employee.setName("Regular Employee");
        employee.setEmail("employee@sentinelai.com");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.ACTIVE);

        solverA = new User();
        solverA.setId("solver-a");
        solverA.setName("Solver Alice");
        solverA.setEmail("alice@sentinelai.com");
        solverA.setRole(UserRole.ISSUE_SOLVER);
        solverA.setStatus(UserStatus.ACTIVE);

        solverB = new User();
        solverB.setId("solver-b");
        solverB.setName("Solver Bob");
        solverB.setEmail("bob@sentinelai.com");
        solverB.setRole(UserRole.ISSUE_SOLVER);
        solverB.setStatus(UserStatus.ACTIVE);

        inactiveSolver = new User();
        inactiveSolver.setId("solver-inactive");
        inactiveSolver.setName("Inactive Solver");
        inactiveSolver.setEmail("inactive@sentinelai.com");
        inactiveSolver.setRole(UserRole.ISSUE_SOLVER);
        inactiveSolver.setStatus(UserStatus.INACTIVE);

        task = new RemediationTask();
        task.setId("REM-2026-0001");
        task.setTaskId("REM-2026-0001");
        task.setSourceEntityType(RemediationSourceType.VULNERABILITY);
        task.setSourceEntityId("VULN-2026-0010");
        task.setSourceEntityName("SQL Injection in Auth API");
        task.setTitle("Patch SQL Injection in Auth Endpoint");
        task.setDescription("Update SQL queries to use parameterized prepared statements.");
        task.setPriority(RemediationPriority.CRITICAL);
        task.setStatus(RemediationStatus.ASSIGNED);
        task.setAssigneeId("solver-a");
        task.setAssignedByUserId("admin-1");
        task.setDueDate(Instant.now().plusSeconds(86400 * 3));
        task.setTimeline(new ArrayList<>());
        task.setCreatedAt(Instant.now());
        task.setUpdatedAt(Instant.now());
    }

    @Nested
    @DisplayName("Task Creation & Assignment Tests")
    class CreationAndAssignmentTests {

        @Test
        @DisplayName("1 & 2. Valid creation and assignment succeeds with notification and audit")
        void create_validRequest_success() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("VULNERABILITY")
                    .sourceEntityId("VULN-2026-0010")
                    .sourceEntityName("SQL Injection")
                    .title("Patch SQL Injection")
                    .description("Fix query parameterization")
                    .priority("HIGH")
                    .assigneeId("solver-a")
                    .dueDate(Instant.now().plusSeconds(86400))
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(vulnerabilityRepository.existsById("VULN-2026-0010")).thenReturn(true);
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    RemediationSourceType.VULNERABILITY, "VULN-2026-0010", RemediationStatus.CLOSED))
                    .thenReturn(Optional.empty());
            when(userService.findById("solver-a")).thenReturn(solverA);
            when(sequenceGeneratorService.nextFormattedId("remediation_seq", "REM")).thenReturn("REM-2026-0001");
            when(remediationTaskMapper.toEntity(request)).thenReturn(task);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").taskId("REM-2026-0001").build());

            RemediationTaskResponse response = remediationTaskService.create(request, "admin-1");

            assertNotNull(response);
            assertEquals("REM-2026-0001", response.getTaskId());

            verify(remediationTaskRepository).save(any(RemediationTask.class));
            verify(notificationService).createNotification(
                    eq("solver-a"),
                    eq(NotificationType.TASK_ASSIGNED),
                    contains("Remediation Task Assigned"),
                    anyString(),
                    eq("REM-2026-0001"),
                    anyMap()
            );
        }

        @Test
        @DisplayName("3. Invalid assignee (assignee not found) throws exception")
        void create_assigneeNotFound_throws() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("RISK")
                    .sourceEntityId("RSK-001")
                    .title("Mitigate Risk")
                    .priority("MEDIUM")
                    .assigneeId("non-existent")
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(riskRepository.existsById("RSK-001")).thenReturn(true);
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    RemediationSourceType.RISK, "RSK-001", RemediationStatus.CLOSED))
                    .thenReturn(Optional.empty());
            when(userService.findById("non-existent")).thenThrow(new ResourceNotFoundException("User not found"));

            assertThrows(ResourceNotFoundException.class, () -> remediationTaskService.create(request, "admin-1"));
            verify(remediationTaskRepository, never()).save(any());
        }

        @Test
        @DisplayName("4. Inactive assignee throws BadRequestException")
        void create_inactiveAssignee_throwsBadRequest() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("COMPLIANCE_GAP")
                    .sourceEntityId("GAP-001")
                    .title("Fix Compliance Gap")
                    .priority("MEDIUM")
                    .assigneeId("solver-inactive")
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(complianceGapRepository.existsById("GAP-001")).thenReturn(true);
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    RemediationSourceType.COMPLIANCE_GAP, "GAP-001", RemediationStatus.CLOSED))
                    .thenReturn(Optional.empty());
            when(userService.findById("solver-inactive")).thenReturn(inactiveSolver);

            BadRequestException ex = assertThrows(BadRequestException.class, () -> remediationTaskService.create(request, "admin-1"));
            assertTrue(ex.getMessage().contains("ACTIVE"));
            verify(remediationTaskRepository, never()).save(any());
        }

        @Test
        @DisplayName("5. Assignee without ISSUE_SOLVER role throws BadRequestException")
        void create_nonIssueSolverAssignee_throwsBadRequest() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("VULNERABILITY")
                    .sourceEntityId("VULN-001")
                    .title("Fix Bug")
                    .priority("LOW")
                    .assigneeId("emp-1")
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(vulnerabilityRepository.existsById("VULN-001")).thenReturn(true);
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    RemediationSourceType.VULNERABILITY, "VULN-001", RemediationStatus.CLOSED))
                    .thenReturn(Optional.empty());
            when(userService.findById("emp-1")).thenReturn(employee);

            BadRequestException ex = assertThrows(BadRequestException.class, () -> remediationTaskService.create(request, "admin-1"));
            assertTrue(ex.getMessage().contains("ISSUE_SOLVER"));
            verify(remediationTaskRepository, never()).save(any());
        }

        @Test
        @DisplayName("Source entity does not exist throws ResourceNotFoundException")
        void create_sourceNotFound_throwsResourceNotFound() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("VULNERABILITY")
                    .sourceEntityId("NON-EXISTENT-VULN")
                    .title("Patch Vulnerability")
                    .assigneeId("solver-a")
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(vulnerabilityRepository.existsById("NON-EXISTENT-VULN")).thenReturn(false);

            assertThrows(ResourceNotFoundException.class, () -> remediationTaskService.create(request, "admin-1"));
            verify(remediationTaskRepository, never()).save(any());
        }

        @Test
        @DisplayName("Duplicate active remediation task for same source throws ConflictException")
        void create_duplicateActiveTask_throwsConflictException() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("VULNERABILITY")
                    .sourceEntityId("VULN-2026-0010")
                    .title("Duplicate Patch Task")
                    .assigneeId("solver-a")
                    .build();

            when(userService.findById("admin-1")).thenReturn(admin);
            when(vulnerabilityRepository.existsById("VULN-2026-0010")).thenReturn(true);
            RemediationTask activeExisting = new RemediationTask();
            activeExisting.setTaskId("REM-2026-0001");
            activeExisting.setStatus(RemediationStatus.IN_PROGRESS);
            when(remediationTaskRepository.findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
                    RemediationSourceType.VULNERABILITY, "VULN-2026-0010", RemediationStatus.CLOSED))
                    .thenReturn(Optional.of(activeExisting));

            ConflictException ex = assertThrows(ConflictException.class, () -> remediationTaskService.create(request, "admin-1"));
            assertTrue(ex.getMessage().contains("already exists"));
            verify(remediationTaskRepository, never()).save(any());
        }

        @Test
        @DisplayName("14. Unauthorized task creation by Employee throws ForbiddenException")
        void create_byEmployee_throwsForbidden() {
            CreateRemediationTaskRequest request = CreateRemediationTaskRequest.builder()
                    .sourceEntityType("VULNERABILITY")
                    .sourceEntityId("VULN-001")
                    .title("Fix Bug")
                    .priority("LOW")
                    .assigneeId("solver-a")
                    .build();

            when(userService.findById("emp-1")).thenReturn(employee);

            assertThrows(ForbiddenException.class, () -> remediationTaskService.create(request, "emp-1"));
            verify(remediationTaskRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Issue Solver Scoping & Isolation Tests")
    class SolverScopingTests {

        @Test
        @DisplayName("6. Solver sees only own assigned tasks via getAssignedTasks")
        void getAssignedTasks_scopedToSolver() {
            Pageable pageable = PageRequest.of(0, 10);
            List<RemediationTask> list = List.of(task);
            Page<RemediationTask> page = new PageImpl<>(list, pageable, 1);

            when(userService.findById("solver-a")).thenReturn(solverA);
            when(remediationTaskRepository.findByAssigneeId("solver-a", pageable)).thenReturn(page);
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").build());

            Page<RemediationTaskResponse> result = remediationTaskService.getAssignedTasks(pageable, "solver-a");

            assertNotNull(result);
            assertEquals(1, result.getTotalElements());
            verify(remediationTaskRepository).findByAssigneeId("solver-a", pageable);
            verify(remediationTaskRepository, never()).findAll(pageable);
        }

        @Test
        @DisplayName("7. Solver A can access own task, but cannot access Solver B's task")
        void solver_cannotAccessOtherSolversTask() {
            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("solver-b")).thenReturn(solverB);

            // Solver B attempts to view Solver A's task
            assertThrows(ForbiddenException.class, () -> remediationTaskService.getById("REM-2026-0001", "solver-b"));

            // Solver A accesses own task
            when(userService.findById("solver-a")).thenReturn(solverA);
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").build());

            assertDoesNotThrow(() -> remediationTaskService.getById("REM-2026-0001", "solver-a"));
        }
    }

    @Nested
    @DisplayName("Remediation Lifecycle State Machine Tests")
    class LifecycleTests {

        @Test
        @DisplayName("8. ASSIGNED -> IN_PROGRESS transition succeeds")
        void transition_assignedToInProgress_success() {
            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("solver-a")).thenReturn(solverA);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(i -> i.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").status(RemediationStatus.IN_PROGRESS).build());

            UpdateRemediationStatusRequest req = UpdateRemediationStatusRequest.builder()
                    .status("IN_PROGRESS")
                    .note("Started investigation")
                    .build();

            RemediationTaskResponse res = remediationTaskService.updateStatus("REM-2026-0001", req, "solver-a");

            assertEquals(RemediationStatus.IN_PROGRESS, task.getStatus());
            verify(remediationTaskRepository).save(task);
            verify(notificationService).createNotification(eq("solver-a"), eq(NotificationType.TASK_STATUS_CHANGED), anyString(), anyString(), anyString(), anyMap());
        }

        @Test
        @DisplayName("9. IN_PROGRESS -> RESOLVED transition succeeds with resolutionSummary")
        void transition_inProgressToResolved_success() {
            task.setStatus(RemediationStatus.IN_PROGRESS);

            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("solver-a")).thenReturn(solverA);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(i -> i.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").status(RemediationStatus.RESOLVED).build());

            ResolveRemediationTaskRequest req = ResolveRemediationTaskRequest.builder()
                    .resolutionSummary("Applied prepared statement sanitization to auth endpoint")
                    .build();

            RemediationTaskResponse res = remediationTaskService.resolve("REM-2026-0001", req, "solver-a");

            assertEquals(RemediationStatus.RESOLVED, task.getStatus());
            assertEquals("Applied prepared statement sanitization to auth endpoint", task.getResolutionSummary());
            assertNotNull(task.getResolvedAt());
            verify(notificationService).createNotification(eq("admin-1"), eq(NotificationType.TASK_RESOLVED), anyString(), anyString(), eq("REM-2026-0001"), anyMap());
        }

        @Test
        @DisplayName("10. RESOLVED -> VERIFIED transition by Admin succeeds; Solver forbidden from verifying")
        void transition_resolvedToVerified_success() {
            task.setStatus(RemediationStatus.RESOLVED);
            task.setResolutionSummary("Fixed issue");

            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("solver-a")).thenReturn(solverA);

            VerifyRemediationTaskRequest verifyReq = VerifyRemediationTaskRequest.builder()
                    .approved(true)
                    .verificationNotes("Code review confirmed parameterized queries.")
                    .build();

            // Solver attempts to verify own task -> Forbidden!
            assertThrows(ForbiddenException.class, () -> remediationTaskService.verify("REM-2026-0001", verifyReq, "solver-a"));

            // Admin verifies task -> Success
            when(userService.findById("admin-1")).thenReturn(admin);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(i -> i.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").status(RemediationStatus.VERIFIED).build());

            RemediationTaskResponse res = remediationTaskService.verify("REM-2026-0001", verifyReq, "admin-1");

            assertEquals(RemediationStatus.VERIFIED, task.getStatus());
            assertEquals("admin-1", task.getVerifiedByUserId());
            assertNotNull(task.getVerifiedAt());
            verify(notificationService).createNotification(eq("solver-a"), eq(NotificationType.TASK_VERIFIED), anyString(), anyString(), eq("REM-2026-0001"), anyMap());
        }

        @Test
        @DisplayName("11. VERIFIED -> CLOSED transition by Admin succeeds")
        void transition_verifiedToClosed_success() {
            task.setStatus(RemediationStatus.VERIFIED);
            task.setVerifiedByUserId("admin-1");

            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("admin-1")).thenReturn(admin);
            when(remediationTaskRepository.save(any(RemediationTask.class))).thenAnswer(i -> i.getArgument(0));
            when(remediationTaskMapper.toResponse(any(), any(), any(), any()))
                    .thenReturn(RemediationTaskResponse.builder().id("REM-2026-0001").status(RemediationStatus.CLOSED).build());

            RemediationTaskResponse res = remediationTaskService.close("REM-2026-0001", "admin-1");

            assertEquals(RemediationStatus.CLOSED, task.getStatus());
            assertNotNull(task.getClosedAt());
            verify(notificationService).createNotification(eq("solver-a"), eq(NotificationType.TASK_CLOSED), anyString(), anyString(), eq("REM-2026-0001"), anyMap());
        }

        @Test
        @DisplayName("12. Invalid status transitions are rejected")
        void transition_invalid_throwsBadRequest() {
            // Cannot close directly from ASSIGNED
            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));
            when(userService.findById("admin-1")).thenReturn(admin);

            assertThrows(BadRequestException.class, () -> remediationTaskService.close("REM-2026-0001", "admin-1"));

            // Cannot verify un-resolved task
            VerifyRemediationTaskRequest verifyReq = VerifyRemediationTaskRequest.builder().approved(true).build();
            assertThrows(BadRequestException.class, () -> remediationTaskService.verify("REM-2026-0001", verifyReq, "admin-1"));
        }

        @Test
        @DisplayName("13. CLOSED is terminal: cannot be modified or transitioned")
        void closedIsTerminal_cannotBeModified() {
            task.setStatus(RemediationStatus.CLOSED);

            when(remediationTaskRepository.findById("REM-2026-0001")).thenReturn(Optional.of(task));

            UpdateRemediationStatusRequest statusReq = UpdateRemediationStatusRequest.builder()
                    .status("IN_PROGRESS")
                    .build();

            assertThrows(BadRequestException.class, () -> remediationTaskService.updateStatus("REM-2026-0001", statusReq, "admin-1"));
            assertThrows(BadRequestException.class, () -> remediationTaskService.close("REM-2026-0001", "admin-1"));
        }

        @Test
        @DisplayName("14. getSolvers returns active solvers from repository")
        void getSolvers_returnsActiveSolvers() {
            when(userRepository.findByRoleInAndDeletedFalse(anyCollection()))
                    .thenReturn(java.util.List.of(solverA, solverB, inactiveSolver));

            var result = remediationTaskService.getSolvers();
            assertEquals(2, result.size());
            assertEquals("Solver Alice", result.get(0).getName());
            assertEquals("Solver Bob", result.get(1).getName());
        }
    }
}
