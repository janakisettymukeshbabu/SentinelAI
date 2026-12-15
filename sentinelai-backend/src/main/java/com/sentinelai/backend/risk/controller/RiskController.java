package com.sentinelai.backend.risk.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.risk.dto.request.CreateRiskRequest;
import com.sentinelai.backend.risk.dto.request.RiskFilterRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskStatusRequest;
import com.sentinelai.backend.risk.dto.response.RiskMatrixCellResponse;
import com.sentinelai.backend.risk.dto.response.RiskResponse;
import com.sentinelai.backend.risk.dto.response.RiskStatisticsResponse;
import com.sentinelai.backend.risk.service.RiskService;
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
 * Risk Management CRUD + status transitions + search/filter/pagination +
 * stats + risk matrix. Same permission/security convention as the Asset,
 * Incident, and Vulnerability modules: reads require {@code read}, mutations
 * require {@code write}, both granted via the authenticated user's role/
 * permission set (Module 1).
 */
@RestController
@RequestMapping("/api/v1/risks")
@RequiredArgsConstructor
@Tag(name = "Risks", description = "Enterprise risk register: CRUD, status transitions, search/filter, statistics, and risk matrix")
@SecurityRequirement(name = "bearerAuth")
public class RiskController {

    private final RiskService riskService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list risks",
            description = "Filter by category, status, level, owner, and affected asset, plus free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<RiskResponse>>> search(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String affectedAsset,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        RiskFilterRequest filter = new RiskFilterRequest();
        filter.setCategory(category);
        filter.setStatus(status);
        filter.setLevel(level);
        filter.setOwner(owner);
        filter.setAffectedAsset(affectedAsset);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<RiskResponse> result = riskService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get risk register statistics")
    public ResponseEntity<ApiResponse<RiskStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(riskService.getStats());
    }

    @GetMapping("/matrix")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get the 5x5 likelihood/impact risk matrix",
            description = "One entry per populated (likelihood, impact) cell, with the risk ids that fall into it.")
    public ResponseEntity<ApiResponse<List<RiskMatrixCellResponse>>> getMatrix() {
        return ApiResponseFactory.ok(riskService.getMatrix());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single risk by id")
    public ResponseEntity<ApiResponse<RiskResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(riskService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Register a new risk",
            description = "Status is always IDENTIFIED on creation; riskScore is always server-computed as likelihood x impact.")
    public ResponseEntity<ApiResponse<RiskResponse>> create(@Valid @RequestBody CreateRiskRequest request) {
        return ApiResponseFactory.created(riskService.create(request), "Risk created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Update an existing risk",
            description = "Partial update - fields omitted from the body are left unchanged. Status is not changed here; use the dedicated endpoint.")
    public ResponseEntity<ApiResponse<RiskResponse>> update(@PathVariable String id, @Valid @RequestBody UpdateRiskRequest request) {
        return ApiResponseFactory.ok(riskService.update(id, request), "Risk updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete a risk", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        riskService.delete(id);
        return ApiResponseFactory.noContent("Risk deleted successfully");
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Transition a risk's status")
    public ResponseEntity<ApiResponse<RiskResponse>> updateStatus(@PathVariable String id,
                                                                   @Valid @RequestBody UpdateRiskStatusRequest request) {
        return ApiResponseFactory.ok(riskService.updateStatus(id, request), "Risk status updated successfully");
    }
}
