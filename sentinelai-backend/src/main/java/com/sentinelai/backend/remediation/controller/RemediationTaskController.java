package com.sentinelai.backend.remediation.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.RemediationTaskFilterRequest;
import com.sentinelai.backend.remediation.dto.request.ResolveRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.request.UpdateRemediationStatusRequest;
import com.sentinelai.backend.remediation.dto.request.VerifyRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationStatisticsResponse;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.service.RemediationTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/remediation/tasks")
@RequiredArgsConstructor
@Tag(name = "Remediation Tasks", description = "Core Remediation Engine: work queue, assignment, lifecycle verification and closure")
@SecurityRequirement(name = "bearerAuth")
public class RemediationTaskController {

    private final RemediationTaskService remediationTaskService;

    @GetMapping
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Search and list remediation tasks",
            description = "Admin/analyst view. Filter by status, sourceType, assigneeId, priority, plus search text.")
    public ResponseEntity<ApiResponse<List<RemediationTaskResponse>>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sourceEntityType,
            @RequestParam(required = false) String assigneeId,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection,
            Authentication authentication) {

        RemediationTaskFilterRequest filter = RemediationTaskFilterRequest.builder()
                .status(status)
                .sourceEntityType(sourceEntityType)
                .assigneeId(assigneeId)
                .priority(priority)
                .search(search)
                .build();

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<RemediationTaskResponse> result = remediationTaskService.search(filter, pageable, authentication.getName());

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/assigned")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get tasks assigned to the authenticated Issue Solver",
            description = "Crucial endpoint for Issue Solver work queue. Scoped strictly by the authenticated caller's identity.")
    public ResponseEntity<ApiResponse<List<RemediationTaskResponse>>> getAssigned(
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection,
            Authentication authentication) {

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<RemediationTaskResponse> result = remediationTaskService.getAssignedTasks(pageable, authentication.getName());

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get remediation task statistics")
    public ResponseEntity<ApiResponse<RemediationStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(remediationTaskService.getStats());
    }

    @GetMapping("/solvers")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get active issue solvers eligible for task assignment")
    public ResponseEntity<ApiResponse<List<com.sentinelai.backend.remediation.dto.response.RemediationUserDto>>> getSolvers() {
        return ApiResponseFactory.ok(remediationTaskService.getSolvers());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get remediation task details by ID",
            description = "Issue Solvers can only access tasks assigned to them. Returns 403 Forbidden otherwise.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> getById(
            @PathVariable String id,
            Authentication authentication) {
        return ApiResponseFactory.ok(remediationTaskService.getById(id, authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Create and assign a remediation task",
            description = "Only administrative/security officer roles may create tasks. Assignee must be an active ISSUE_SOLVER.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> create(
            @Valid @RequestBody CreateRemediationTaskRequest request,
            Authentication authentication) {
        RemediationTaskResponse created = remediationTaskService.create(request, authentication.getName());
        return ApiResponseFactory.created(created);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Update remediation task status",
            description = "Used to transition ASSIGNED -> IN_PROGRESS.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateRemediationStatusRequest request,
            Authentication authentication) {
        return ApiResponseFactory.ok(remediationTaskService.updateStatus(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Resolve a remediation task",
            description = "Moves task from IN_PROGRESS -> RESOLVED. Requires resolutionSummary.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> resolve(
            @PathVariable String id,
            @Valid @RequestBody ResolveRemediationTaskRequest request,
            Authentication authentication) {
        return ApiResponseFactory.ok(remediationTaskService.resolve(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Verify a resolved remediation task",
            description = "Authorized verifiers verify or reject a RESOLVED task. Issue Solvers cannot verify tasks.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> verify(
            @PathVariable String id,
            @Valid @RequestBody VerifyRemediationTaskRequest request,
            Authentication authentication) {
        return ApiResponseFactory.ok(remediationTaskService.verify(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Close a verified remediation task",
            description = "Moves VERIFIED -> CLOSED. Terminal state. Only administrators can close tasks.")
    public ResponseEntity<ApiResponse<RemediationTaskResponse>> close(
            @PathVariable String id,
            Authentication authentication) {
        return ApiResponseFactory.ok(remediationTaskService.close(id, authentication.getName()));
    }
}
