package com.sentinelai.backend.remediation.service;

import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.RemediationTaskFilterRequest;
import com.sentinelai.backend.remediation.dto.request.ResolveRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.UpdateRemediationStatusRequest;
import com.sentinelai.backend.remediation.dto.request.VerifyRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationStatisticsResponse;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RemediationTaskService {

    /**
     * Create and assign a new remediation task. Only administrative roles may create tasks.
     * Validates assignee existence, ACTIVE status, and ISSUE_SOLVER role.
     */
    RemediationTaskResponse create(CreateRemediationTaskRequest request, String actorId);

    /**
     * Search and list remediation tasks with filtering and pagination.
     * Accessible by Admins and security officers.
     */
    Page<RemediationTaskResponse> search(RemediationTaskFilterRequest filter, Pageable pageable, String actorId);

    /**
     * Get tasks assigned to the authenticated Issue Solver.
     * The query is strictly scoped to actorId.
     */
    Page<RemediationTaskResponse> getAssignedTasks(Pageable pageable, String actorId);

    /**
     * Get a single task by ID. Issue Solvers may only access tasks assigned to them.
     */
    RemediationTaskResponse getById(String id, String actorId);

    /**
     * Update task status (e.g. ASSIGNED -> IN_PROGRESS).
     */
    RemediationTaskResponse updateStatus(String id, UpdateRemediationStatusRequest request, String actorId);

    /**
     * Mark a task as resolved (IN_PROGRESS -> RESOLVED). Requires resolutionSummary.
     */
    RemediationTaskResponse resolve(String id, ResolveRemediationTaskRequest request, String actorId);

    /**
     * Verify a resolved task (RESOLVED -> VERIFIED, or back to IN_PROGRESS if rejected).
     * Solvers cannot verify their own tasks.
     */
    RemediationTaskResponse verify(String id, VerifyRemediationTaskRequest request, String actorId);

    /**
     * Close a verified task (VERIFIED -> CLOSED). Terminal state.
     */
    RemediationTaskResponse close(String id, String actorId);

    /**
     * Aggregated statistics for remediation tasks.
     */
    RemediationStatisticsResponse getStats();

    /**
     * Get active solvers eligible for task assignment.
     */
    java.util.List<com.sentinelai.backend.remediation.dto.response.RemediationUserDto> getSolvers();
}
