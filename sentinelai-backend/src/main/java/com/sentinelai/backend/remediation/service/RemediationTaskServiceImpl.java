package com.sentinelai.backend.remediation.service;

import com.sentinelai.backend.common.annotation.Auditable;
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
import com.sentinelai.backend.remediation.dto.response.RemediationStatisticsResponse;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.dto.response.RemediationUserDto;
import com.sentinelai.backend.remediation.mapper.RemediationTaskMapper;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.remediation.model.RemediationTimelineEvent;
import com.sentinelai.backend.remediation.repository.RemediationTaskRepository;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.asset.service.AssetService;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.repository.UserRepository;
import com.sentinelai.backend.user.service.UserService;
import com.sentinelai.backend.vulnerability.model.Vulnerability;
import com.sentinelai.backend.vulnerability.model.VulnerabilityRemediation;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RemediationTaskServiceImpl implements RemediationTaskService {

    private static final String SEQUENCE_NAME = "remediation_seq";
    private static final String ID_PREFIX = "REM";

    private final RemediationTaskRepository remediationTaskRepository;
    private final RemediationTaskMapper remediationTaskMapper;
    private final UserService userService;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final NotificationService notificationService;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final RiskRepository riskRepository;
    private final ComplianceGapRepository complianceGapRepository;
    private final AssetService assetService;
    private final UserRepository userRepository;
    private final com.sentinelai.backend.compliance.repository.ComplianceControlRepository complianceControlRepository;
    private final com.sentinelai.backend.compliance.service.ComplianceAssessmentService complianceAssessmentService;

    @Override
    @Auditable(action = "REMEDIATION_TASK_CREATED", entityType = "RemediationTask")
    public RemediationTaskResponse create(CreateRemediationTaskRequest request, String actorId) {
        User actor = userService.findById(actorId);
        UserRole actorRole = actor.getRole();

        if (actorRole != UserRole.SUPER_ADMIN && actorRole != UserRole.ADMIN
                && actorRole != UserRole.SECURITY_ANALYST && actorRole != UserRole.COMPLIANCE_OFFICER) {
            throw new ForbiddenException("Access denied: Only administrators and security officers can create remediation tasks.");
        }

        // 1. Verify sourceEntityType is supported
        if (request.getSourceEntityType() == null || request.getSourceEntityType().isBlank()) {
            throw new BadRequestException("Source entity type is required.");
        }

        RemediationSourceType sourceType;
        try {
            sourceType = RemediationSourceType.valueOf(request.getSourceEntityType().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid source entity type: " + request.getSourceEntityType());
        }

        // 2. Verify sourceEntityId is provided
        if (request.getSourceEntityId() == null || request.getSourceEntityId().isBlank()) {
            throw new BadRequestException("Source entity ID is required.");
        }
        String sourceId = request.getSourceEntityId().trim();

        // 3. Verify source entity exists in real database
        switch (sourceType) {
            case VULNERABILITY -> {
                if (!vulnerabilityRepository.existsById(sourceId)) {
                    throw ResourceNotFoundException.of("Vulnerability", sourceId);
                }
            }
            case RISK -> {
                if (!riskRepository.existsById(sourceId)) {
                    throw ResourceNotFoundException.of("Risk", sourceId);
                }
            }
            case COMPLIANCE_GAP -> {
                if (!complianceGapRepository.existsById(sourceId)) {
                    throw ResourceNotFoundException.of("ComplianceGap", sourceId);
                }
            }
            default -> throw new BadRequestException("Unsupported source entity type: " + sourceType);
        }

        // 4. Server-side check: Prevent duplicate active remediation tasks for the same source entity
        Optional<RemediationTask> existingActiveTask = remediationTaskRepository
                .findBySourceEntityTypeAndSourceEntityIdAndStatusNot(sourceType, sourceId, RemediationStatus.CLOSED);
        if (existingActiveTask.isPresent()) {
            throw new ConflictException("A remediation task (" + existingActiveTask.get().getTaskId()
                    + ") already exists for this " + sourceType.name().toLowerCase().replace('_', ' ') + ".");
        }

        // 5. Verify assignee exists, is ACTIVE, and has ISSUE_SOLVER role
        User assignee = userService.findById(request.getAssigneeId());
        if (assignee.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Assignee account is not ACTIVE.");
        }
        if (assignee.getRole() != UserRole.ISSUE_SOLVER) {
            throw new BadRequestException("Assignee must have the ISSUE_SOLVER role.");
        }

        // 4. Generate ID
        String taskId = sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX);

        RemediationTask task = remediationTaskMapper.toEntity(request);
        task.setId(taskId);
        task.setTaskId(taskId);
        task.setAssignedByUserId(actorId);
        task.setStatus(RemediationStatus.ASSIGNED);
        Instant now = Instant.now();
        task.setCreatedAt(now);
        task.setUpdatedAt(now);

        if (task.getTimeline() == null) {
            task.setTimeline(new ArrayList<>());
        }
        task.getTimeline().add(RemediationTimelineEvent.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(now)
                .actorId(actorId)
                .actorName(actor.getName())
                .action("ASSIGNED")
                .note("Remediation task created and assigned to " + assignee.getName())
                .build());

        // Synchronize source vulnerability details & solver assignment (Directive 5: ASSIGNED does NOT change status)
        if (sourceType == RemediationSourceType.VULNERABILITY) {
            vulnerabilityRepository.findByIdAndDeletedFalse(sourceId).ifPresent(vuln -> {
                if ((task.getPrimaryAssetId() == null || task.getPrimaryAssetId().isBlank())
                        && vuln.getPrimaryAssetId() != null && !vuln.getPrimaryAssetId().isBlank()) {
                    task.setPrimaryAssetId(vuln.getPrimaryAssetId());
                }
                if (vuln.getRemediation() == null) {
                    vuln.setRemediation(new VulnerabilityRemediation());
                }
                vuln.getRemediation().setAssignedTo(assignee.getName());
                if (vuln.getRemediation().getStatus() == null) {
                    vuln.getRemediation().setStatus(com.sentinelai.backend.vulnerability.model.RemediationStatus.NOT_STARTED);
                }
                vulnerabilityRepository.save(vuln);
            });
        }

        // Synchronize source compliance gap details & solver assignment (Directive: ASSIGNED does NOT change status)
        if (sourceType == RemediationSourceType.COMPLIANCE_GAP) {
            complianceGapRepository.findByIdAndDeletedFalse(sourceId).ifPresent(gap -> {
                gap.setRemediationTaskId(task.getTaskId());
                gap.setAssigneeId(assignee.getId());
                gap.setOwner(assignee.getName());
                complianceGapRepository.save(gap);
            });
        }

        RemediationTask saved = remediationTaskRepository.save(task);

        // 5. Notify Assignee
        try {
            Map<String, String> metadata = new HashMap<>();
            metadata.put("taskId", saved.getTaskId());
            metadata.put("sourceType", saved.getSourceEntityType().name());
            metadata.put("screen", "RemediationTaskDetails");

            notificationService.createNotification(
                    assignee.getId(),
                    NotificationType.TASK_ASSIGNED,
                    "New Remediation Task Assigned",
                    "You have been assigned remediation task " + saved.getTaskId() + ": " + saved.getTitle(),
                    saved.getTaskId(),
                    metadata
            );
        } catch (Exception e) {
            log.error("Failed to send assignment notification for task {}: {}", saved.getTaskId(), e.getMessage());
        }

        return buildResponse(saved);
    }

    @Override
    public Page<RemediationTaskResponse> search(RemediationTaskFilterRequest filter, Pageable pageable, String actorId) {
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        String assigneeId = filter.getAssigneeId();

        // Enforce: ISSUE_SOLVER can ONLY view their own tasks!
        if (role == UserRole.ISSUE_SOLVER) {
            assigneeId = actorId;
        } else if (role == UserRole.EMPLOYEE) {
            throw new ForbiddenException("Access denied: Employees cannot view remediation tasks.");
        }

        RemediationStatus status = parseStatusOrNull(filter.getStatus());
        RemediationSourceType sourceType = parseSourceTypeOrNull(filter.getSourceEntityType());
        RemediationPriority priority = parsePriorityOrNull(filter.getPriority());
        String search = (filter.getSearch() != null && !filter.getSearch().isBlank()) ? filter.getSearch().trim() : null;

        Page<RemediationTask> page = remediationTaskRepository.search(status, sourceType, assigneeId, priority, search, pageable);
        return page.map(this::buildResponse);
    }

    @Override
    public Page<RemediationTaskResponse> getAssignedTasks(Pageable pageable, String actorId) {
        User actor = userService.findById(actorId);
        if (actor.getRole() != UserRole.ISSUE_SOLVER && actor.getRole() != UserRole.ADMIN && actor.getRole() != UserRole.SUPER_ADMIN) {
            throw new ForbiddenException("Access denied: You are not authorized to access the Issue Solver work queue.");
        }

        // Strictly scoped by actorId
        Page<RemediationTask> page = remediationTaskRepository.findByAssigneeId(actorId, pageable);
        return page.map(this::buildResponse);
    }

    @Override
    public RemediationTaskResponse getById(String id, String actorId) {
        RemediationTask task = findActiveOrThrow(id);
        authorizeResource(task, actorId);
        return buildResponse(task);
    }

    @Override
    @Auditable(action = "REMEDIATION_TASK_STATUS_CHANGED", entityType = "RemediationTask")
    public RemediationTaskResponse updateStatus(String id, UpdateRemediationStatusRequest request, String actorId) {
        RemediationTask task = findActiveOrThrow(id);
        assertNotClosed(task);
        authorizeResource(task, actorId);

        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        RemediationStatus current = task.getStatus();
        RemediationStatus target = parseStatusOrThrow(request.getStatus());

        if (current == target) {
            return buildResponse(task);
        }

        // Validate transitions allowed via status endpoint
        // ASSIGNED -> IN_PROGRESS
        if (current == RemediationStatus.ASSIGNED && target == RemediationStatus.IN_PROGRESS) {
            task.setStatus(RemediationStatus.IN_PROGRESS);
        } else {
            throw new BadRequestException("Invalid status transition from " + current + " to " + target +
                    ". Use specific resolve/verify/close endpoints.");
        }

        Instant now = Instant.now();
        task.setUpdatedAt(now);
        String note = (request.getNote() != null && !request.getNote().isBlank())
                ? request.getNote().trim()
                : "Status updated from " + current + " to " + target;

        task.getTimeline().add(RemediationTimelineEvent.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(now)
                .actorId(actorId)
                .actorName(actor.getName())
                .action("STATUS_CHANGED")
                .note(note)
                .build());

        RemediationTask saved = remediationTaskRepository.save(task);

        // Synchronize source vulnerability: Directive 6: Only IN_PROGRESS -> vulnerability IN_REMEDIATION
        if (saved.getSourceEntityType() == RemediationSourceType.VULNERABILITY) {
            vulnerabilityRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(vuln -> {
                vuln.setStatus(VulnerabilityStatus.IN_REMEDIATION);
                if (vuln.getRemediation() == null) {
                    vuln.setRemediation(new VulnerabilityRemediation());
                }
                vuln.getRemediation().setStatus(com.sentinelai.backend.vulnerability.model.RemediationStatus.IN_PROGRESS);
                vulnerabilityRepository.save(vuln);
            }, () -> log.warn("Source vulnerability {} for task {} not found during status update",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Synchronize source compliance gap: IN_PROGRESS
        if (saved.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP) {
            complianceGapRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(gap -> {
                gap.setStatus(com.sentinelai.backend.compliance.model.GapStatus.IN_PROGRESS);
                complianceGapRepository.save(gap);
            }, () -> log.warn("Source compliance gap {} for task {} not found during status update",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Notify
        notifyStatusChange(saved, "Status Updated", "Remediation task " + saved.getTaskId() + " status is now " + target);

        return buildResponse(saved);
    }

    @Override
    @Auditable(action = "REMEDIATION_TASK_RESOLVED", entityType = "RemediationTask")
    public RemediationTaskResponse resolve(String id, ResolveRemediationTaskRequest request, String actorId) {
        RemediationTask task = findActiveOrThrow(id);
        assertNotClosed(task);
        authorizeResource(task, actorId);

        User actor = userService.findById(actorId);

        if (task.getStatus() != RemediationStatus.IN_PROGRESS) {
            throw new BadRequestException("Task must be IN_PROGRESS before it can be resolved. Current status: " + task.getStatus());
        }

        if (request.getResolutionSummary() == null || request.getResolutionSummary().trim().isEmpty()) {
            throw new BadRequestException("Resolution summary is required.");
        }

        Instant now = Instant.now();
        task.setStatus(RemediationStatus.RESOLVED);
        task.setResolutionSummary(request.getResolutionSummary().trim());
        task.setResolvedAt(now);
        task.setUpdatedAt(now);

        task.getTimeline().add(RemediationTimelineEvent.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(now)
                .actorId(actorId)
                .actorName(actor.getName())
                .action("RESOLVED")
                .note("Task resolved: " + task.getResolutionSummary())
                .build());

        RemediationTask saved = remediationTaskRepository.save(task);

        // Synchronize source vulnerability: work completed pending verification; status remains IN_REMEDIATION
        if (saved.getSourceEntityType() == RemediationSourceType.VULNERABILITY) {
            vulnerabilityRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(vuln -> {
                if (vuln.getRemediation() == null) {
                    vuln.setRemediation(new VulnerabilityRemediation());
                }
                vuln.getRemediation().setStatus(com.sentinelai.backend.vulnerability.model.RemediationStatus.COMPLETED);
                vulnerabilityRepository.save(vuln);
            }, () -> log.warn("Source vulnerability {} for task {} not found during resolve",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Synchronize source compliance gap: resolution recorded pending verification; status remains IN_PROGRESS
        if (saved.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP) {
            complianceGapRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(gap -> {
                if (saved.getResolutionSummary() != null && !saved.getResolutionSummary().isBlank()) {
                    gap.setRemediation(saved.getResolutionSummary());
                }
                complianceGapRepository.save(gap);
            }, () -> log.warn("Source compliance gap {} for task {} not found during resolve",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Notify Assigner & Admins
        try {
            Map<String, String> metadata = Map.of(
                    "taskId", saved.getTaskId(),
                    "sourceType", saved.getSourceEntityType().name(),
                    "screen", "RemediationTaskDetails"
            );
            if (saved.getAssignedByUserId() != null && !saved.getAssignedByUserId().equals(actorId)) {
                notificationService.createNotification(
                        saved.getAssignedByUserId(),
                        NotificationType.TASK_RESOLVED,
                        "Remediation Task Resolved",
                        "Task " + saved.getTaskId() + " has been resolved by " + actor.getName() + " and requires verification.",
                        saved.getTaskId(),
                        metadata
                );
            }
        } catch (Exception e) {
            log.error("Failed to send resolution notification for task {}: {}", saved.getTaskId(), e.getMessage());
        }

        return buildResponse(saved);
    }

    @Override
    @Auditable(action = "REMEDIATION_TASK_VERIFIED", entityType = "RemediationTask")
    public RemediationTaskResponse verify(String id, VerifyRemediationTaskRequest request, String actorId) {
        RemediationTask task = findActiveOrThrow(id);
        assertNotClosed(task);

        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        // Solvers and employees cannot verify tasks
        if (role == UserRole.ISSUE_SOLVER || role == UserRole.EMPLOYEE) {
            throw new ForbiddenException("Access denied: Solvers and employees cannot verify remediation tasks.");
        }

        if (task.getStatus() != RemediationStatus.RESOLVED) {
            throw new BadRequestException("Only tasks in RESOLVED status can be verified. Current status: " + task.getStatus());
        }

        Instant now = Instant.now();
        task.setUpdatedAt(now);

        boolean approved = request.getApproved() == null || request.getApproved();
        String notes = (request.getVerificationNotes() != null) ? request.getVerificationNotes().trim() : "";

        if (approved) {
            task.setStatus(RemediationStatus.VERIFIED);
            task.setVerifiedByUserId(actorId);
            task.setVerificationNotes(notes);
            task.setVerifiedAt(now);

            task.getTimeline().add(RemediationTimelineEvent.builder()
                    .id(UUID.randomUUID().toString())
                    .timestamp(now)
                    .actorId(actorId)
                    .actorName(actor.getName())
                    .action("VERIFIED")
                    .note("Task verified: " + (notes.isEmpty() ? "Approved" : notes))
                    .build());
        } else {
            // Reopen to IN_PROGRESS upon failed verification
            task.setStatus(RemediationStatus.IN_PROGRESS);
            task.setVerificationNotes(notes);

            task.getTimeline().add(RemediationTimelineEvent.builder()
                    .id(UUID.randomUUID().toString())
                    .timestamp(now)
                    .actorId(actorId)
                    .actorName(actor.getName())
                    .action("VERIFICATION_REJECTED")
                    .note("Verification rejected. Reopened to IN_PROGRESS: " + notes)
                    .build());
        }

        RemediationTask saved = remediationTaskRepository.save(task);

        // Synchronize source vulnerability on verification rejection (Directive 10)
        if (saved.getSourceEntityType() == RemediationSourceType.VULNERABILITY) {
            vulnerabilityRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(vuln -> {
                if (!approved) {
                    vuln.setStatus(VulnerabilityStatus.IN_REMEDIATION);
                    if (vuln.getRemediation() != null) {
                        vuln.getRemediation().setStatus(com.sentinelai.backend.vulnerability.model.RemediationStatus.IN_PROGRESS);
                    }
                    vulnerabilityRepository.save(vuln);
                }
            }, () -> log.warn("Source vulnerability {} for task {} not found during verification",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Synchronize source compliance gap on verification rejection
        if (saved.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP) {
            complianceGapRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(gap -> {
                if (!approved) {
                    gap.setStatus(com.sentinelai.backend.compliance.model.GapStatus.IN_PROGRESS);
                    complianceGapRepository.save(gap);
                }
            }, () -> log.warn("Source compliance gap {} for task {} not found during verification",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Notify Assignee
        try {
            NotificationType nType = approved ? NotificationType.TASK_VERIFIED : NotificationType.TASK_STATUS_CHANGED;
            String msg = approved
                    ? "Your remediation task " + saved.getTaskId() + " has been verified."
                    : "Verification rejected for task " + saved.getTaskId() + ". Reopened to IN_PROGRESS: " + notes;

            notificationService.createNotification(
                    saved.getAssigneeId(),
                    nType,
                    approved ? "Remediation Task Verified" : "Verification Rejected",
                    msg,
                    saved.getTaskId(),
                    Map.of("taskId", saved.getTaskId(), "sourceType", saved.getSourceEntityType().name(), "screen", "RemediationTaskDetails")
            );
        } catch (Exception e) {
            log.error("Failed to send verification notification for task {}: {}", saved.getTaskId(), e.getMessage());
        }

        return buildResponse(saved);
    }

    @Override
    @Auditable(action = "REMEDIATION_TASK_CLOSED", entityType = "RemediationTask")
    public RemediationTaskResponse close(String id, String actorId) {
        RemediationTask task = findActiveOrThrow(id);
        assertNotClosed(task);

        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        if (role != UserRole.SUPER_ADMIN && role != UserRole.ADMIN
                && !(role == UserRole.COMPLIANCE_OFFICER && task.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP)) {
            throw new ForbiddenException("Access denied: Only administrators or compliance officers can close remediation tasks.");
        }

        if (task.getStatus() != RemediationStatus.VERIFIED) {
            throw new BadRequestException("Task must be VERIFIED before it can be closed. Current status: " + task.getStatus());
        }

        Instant now = Instant.now();
        task.setStatus(RemediationStatus.CLOSED);
        task.setClosedAt(now);
        task.setUpdatedAt(now);

        task.getTimeline().add(RemediationTimelineEvent.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(now)
                .actorId(actorId)
                .actorName(actor.getName())
                .action("CLOSED")
                .note("Task closed by " + actor.getName())
                .build());

        RemediationTask saved = remediationTaskRepository.save(task);

        // Synchronize source vulnerability: Directive 7: Only CLOSED -> vulnerability REMEDIATED
        if (saved.getSourceEntityType() == RemediationSourceType.VULNERABILITY) {
            vulnerabilityRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(vuln -> {
                vuln.setStatus(VulnerabilityStatus.REMEDIATED);
                vuln.setRemediatedAt(now);
                if (vuln.getRemediation() == null) {
                    vuln.setRemediation(new VulnerabilityRemediation());
                }
                vuln.getRemediation().setStatus(com.sentinelai.backend.vulnerability.model.RemediationStatus.COMPLETED);
                vulnerabilityRepository.save(vuln);

                // Decrement asset counter: Directive 3: primaryAssetId is authoritative
                String assetId = vuln.getPrimaryAssetId();
                if (assetId == null || assetId.isBlank()) {
                    assetId = saved.getPrimaryAssetId();
                }
                if (assetId != null && !assetId.isBlank()) {
                    assetService.updateVulnerabilityCount(assetId, -1);
                }
            }, () -> log.warn("Source vulnerability {} for task {} not found during close",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Synchronize source compliance gap: Directive 1 & 12: Terminal CLOSED -> gap RESOLVED -> control IMPLEMENTED
        if (saved.getSourceEntityType() == RemediationSourceType.COMPLIANCE_GAP) {
            complianceGapRepository.findByIdAndDeletedFalse(saved.getSourceEntityId()).ifPresentOrElse(gap -> {
                gap.setStatus(com.sentinelai.backend.compliance.model.GapStatus.RESOLVED);
                complianceGapRepository.save(gap);

                // Check unresolved gaps for the control
                String ctrlId = gap.getControlId();
                if (ctrlId != null && !ctrlId.isBlank()) {
                    long unresolvedGaps = complianceGapRepository.countByDeletedFalseAndControlIdAndStatusNot(
                            ctrlId, com.sentinelai.backend.compliance.model.GapStatus.RESOLVED);
                    if (unresolvedGaps == 0) {
                        complianceControlRepository.findByIdAndDeletedFalse(ctrlId)
                                .or(() -> complianceControlRepository.findByControlIdAndDeletedFalse(ctrlId))
                                .ifPresent(ctrl -> {
                                    ctrl.setStatus(com.sentinelai.backend.compliance.model.ControlStatus.IMPLEMENTED);
                                    ctrl.setScore(100.0);
                                    complianceControlRepository.save(ctrl);
                                });
                    }
                }

                // Recalculate affected assessment score
                if (gap.getAssessmentId() != null && !gap.getAssessmentId().isBlank()) {
                    try {
                        complianceAssessmentService.recalculateScore(gap.getAssessmentId());
                    } catch (Exception e) {
                        log.error("Failed to recalculate compliance assessment score for {}: {}",
                                gap.getAssessmentId(), e.getMessage());
                    }
                }
            }, () -> log.warn("Source compliance gap {} for task {} not found during close",
                    saved.getSourceEntityId(), saved.getTaskId()));
        }

        // Notify Assignee
        try {
            notificationService.createNotification(
                    saved.getAssigneeId(),
                    NotificationType.TASK_CLOSED,
                    "Remediation Task Closed",
                    "Remediation task " + saved.getTaskId() + " has been closed.",
                    saved.getTaskId(),
                    Map.of("taskId", saved.getTaskId(), "sourceType", saved.getSourceEntityType().name(), "screen", "RemediationTaskDetails")
            );
        } catch (Exception e) {
            log.error("Failed to send close notification for task {}: {}", saved.getTaskId(), e.getMessage());
        }

        return buildResponse(saved);
    }

    @Override
    public RemediationStatisticsResponse getStats() {
        long total = remediationTaskRepository.count();
        long assigned = remediationTaskRepository.countByStatus(RemediationStatus.ASSIGNED);
        long inProgress = remediationTaskRepository.countByStatus(RemediationStatus.IN_PROGRESS);
        long resolved = remediationTaskRepository.countByStatus(RemediationStatus.RESOLVED);
        long verified = remediationTaskRepository.countByStatus(RemediationStatus.VERIFIED);
        long closed = remediationTaskRepository.countByStatus(RemediationStatus.CLOSED);

        long critical = remediationTaskRepository.countByPriority(RemediationPriority.CRITICAL);
        long high = remediationTaskRepository.countByPriority(RemediationPriority.HIGH);
        long medium = remediationTaskRepository.countByPriority(RemediationPriority.MEDIUM);
        long low = remediationTaskRepository.countByPriority(RemediationPriority.LOW);

        long vulnerabilities = remediationTaskRepository.countBySourceEntityType(RemediationSourceType.VULNERABILITY);
        long risks = remediationTaskRepository.countBySourceEntityType(RemediationSourceType.RISK);
        long complianceGaps = remediationTaskRepository.countBySourceEntityType(RemediationSourceType.COMPLIANCE_GAP);

        List<RemediationStatus> activeStatuses = List.of(RemediationStatus.ASSIGNED, RemediationStatus.IN_PROGRESS);
        long overdue = remediationTaskRepository.countByStatusInAndDueDateBefore(activeStatuses, Instant.now());

        return RemediationStatisticsResponse.builder()
                .total(total)
                .assigned(assigned)
                .inProgress(inProgress)
                .resolved(resolved)
                .verified(verified)
                .closed(closed)
                .critical(critical)
                .high(high)
                .medium(medium)
                .low(low)
                .vulnerabilities(vulnerabilities)
                .risks(risks)
                .complianceGaps(complianceGaps)
                .overdue(overdue)
                .build();
    }

    // --- Helpers ---

    private void authorizeResource(RemediationTask task, String actorId) {
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        if (role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN
                || role == UserRole.SECURITY_ANALYST || role == UserRole.COMPLIANCE_OFFICER
                || role == UserRole.SOC_ANALYST) {
            return;
        }

        if (role == UserRole.ISSUE_SOLVER) {
            if (!actorId.equals(task.getAssigneeId())) {
                throw new ForbiddenException("Access denied: You can only access remediation tasks assigned to you.");
            }
            return;
        }

        throw new ForbiddenException("Access denied: Your role does not allow accessing remediation tasks.");
    }

    private void assertNotClosed(RemediationTask task) {
        if (task.getStatus() == RemediationStatus.CLOSED) {
            throw new BadRequestException("Task is closed and cannot be modified.");
        }
    }

    private RemediationTask findActiveOrThrow(String id) {
        return remediationTaskRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("RemediationTask", id));
    }

    private RemediationTaskResponse buildResponse(RemediationTask task) {
        RemediationUserDto assignee = resolveUser(task.getAssigneeId());
        RemediationUserDto assignedBy = resolveUser(task.getAssignedByUserId());
        RemediationUserDto verifiedBy = resolveUser(task.getVerifiedByUserId());

        return remediationTaskMapper.toResponse(task, assignee, assignedBy, verifiedBy);
    }

    private RemediationUserDto resolveUser(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        try {
            return remediationTaskMapper.toUserDto(userService.findById(userId));
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private void notifyStatusChange(RemediationTask task, String title, String msg) {
        try {
            notificationService.createNotification(
                    task.getAssigneeId(),
                    NotificationType.TASK_STATUS_CHANGED,
                    title,
                    msg,
                    task.getTaskId(),
                    Map.of("taskId", task.getTaskId(), "sourceType", task.getSourceEntityType().name(), "screen", "RemediationTaskDetails")
            );
        } catch (Exception e) {
            log.error("Failed to send status update notification for task {}: {}", task.getTaskId(), e.getMessage());
        }
    }

    private RemediationStatus parseStatusOrNull(String val) {
        if (RemediationTaskFilterRequest.isBlankOrAll(val)) return null;
        try {
            return RemediationStatus.valueOf(val.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid remediation status: " + val);
        }
    }

    private RemediationSourceType parseSourceTypeOrNull(String val) {
        if (RemediationTaskFilterRequest.isBlankOrAll(val)) return null;
        try {
            return RemediationSourceType.valueOf(val.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid source entity type: " + val);
        }
    }

    private RemediationPriority parsePriorityOrNull(String val) {
        if (RemediationTaskFilterRequest.isBlankOrAll(val)) return null;
        try {
            return RemediationPriority.valueOf(val.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid priority: " + val);
        }
    }

    @Override
    public List<RemediationUserDto> getSolvers() {
        if (userRepository == null) {
            return List.of();
        }
        List<User> solvers = userRepository.findByRoleInAndDeletedFalse(List.of(UserRole.ISSUE_SOLVER));
        if (solvers.isEmpty()) {
            solvers = userRepository.findByRoleInAndDeletedFalse(List.of(UserRole.ISSUE_SOLVER, UserRole.ADMIN, UserRole.SUPER_ADMIN, UserRole.SECURITY_ANALYST));
        }
        return solvers.stream()
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .map(u -> RemediationUserDto.builder()
                        .id(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole() != null ? u.getRole().getValue() : null)
                        .department(u.getDepartment())
                        .status(u.getStatus() != null ? u.getStatus().name() : null)
                        .build())
                .toList();
    }

    private RemediationStatus parseStatusOrThrow(String val) {
        if (val == null || val.isBlank()) {
            throw new BadRequestException("Status is required.");
        }
        try {
            return RemediationStatus.valueOf(val.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid remediation status: " + val);
        }
    }
}
