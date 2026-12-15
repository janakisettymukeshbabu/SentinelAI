package com.sentinelai.backend.governance.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.governance.dto.request.CreatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.PolicyFilterRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyStatusRequest;
import com.sentinelai.backend.governance.dto.response.PolicyResponse;
import com.sentinelai.backend.governance.dto.response.PolicyStatisticsResponse;
import com.sentinelai.backend.governance.service.PolicyService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Enterprise Policy Management - CRUD over {@code Policy} records, status
 * workflow, search/filter/pagination, and statistics. Same permission/
 * security convention as every other business module: reads require
 * {@code read}, mutations require {@code write}.
 */
@RestController
@RequestMapping({"/api/v1/governance/policies", "/api/v1/policies"})
@RequiredArgsConstructor
@Tag(name = "Governance", description = "Enterprise policy register: CRUD, review workflow, search/filter, and statistics")
@SecurityRequirement(name = "bearerAuth")
public class PolicyController {

    private final PolicyService policyService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list policies",
            description = "Filter by status, category, and overdue-review, plus free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<PolicyResponse>>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean overdueOnly,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        PolicyFilterRequest filter = new PolicyFilterRequest();
        filter.setStatus(status);
        filter.setCategory(category);
        filter.setOverdueOnly(overdueOnly);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<PolicyResponse> result = policyService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get policy register statistics")
    public ResponseEntity<ApiResponse<PolicyStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(policyService.getStats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single policy by id")
    public ResponseEntity<ApiResponse<PolicyResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(policyService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Create a new policy", description = "Status is always DRAFT on creation.")
    public ResponseEntity<ApiResponse<PolicyResponse>> create(@Valid @RequestBody CreatePolicyRequest request) {
        return ApiResponseFactory.created(policyService.create(request), "Policy created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Update an existing policy",
            description = "Partial update - fields omitted from the body are left unchanged. Status is not changed here; use the dedicated endpoint.")
    public ResponseEntity<ApiResponse<PolicyResponse>> update(@PathVariable String id, @Valid @RequestBody UpdatePolicyRequest request) {
        return ApiResponseFactory.ok(policyService.update(id, request), "Policy updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete a policy", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        policyService.delete(id);
        return ApiResponseFactory.noContent("Policy deleted successfully");
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Transition a policy's status")
    public ResponseEntity<ApiResponse<PolicyResponse>> updateStatus(@PathVariable String id,
                                                                     @Valid @RequestBody UpdatePolicyStatusRequest request) {
        return ApiResponseFactory.ok(policyService.updateStatus(id, request), "Policy status updated successfully");
    }

    @PostMapping("/{id}/link-controls")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Link compliance controls to policy", description = "Associates controls and synchronizes policy link on controls.")
    public ResponseEntity<ApiResponse<PolicyResponse>> linkControls(@PathVariable String id,
                                                                     @RequestBody java.util.List<String> controlIds) {
        return ApiResponseFactory.ok(policyService.linkControls(id, controlIds), "Controls linked to policy successfully");
    }
}
