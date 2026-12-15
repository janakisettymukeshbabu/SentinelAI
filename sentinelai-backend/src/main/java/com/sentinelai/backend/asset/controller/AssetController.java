package com.sentinelai.backend.asset.controller;

import com.sentinelai.backend.asset.dto.request.CreateAssetRequest;
import com.sentinelai.backend.asset.dto.request.UpdateAssetRequest;
import com.sentinelai.backend.asset.dto.response.AssetDto;
import com.sentinelai.backend.asset.dto.response.AssetStatsDto;
import com.sentinelai.backend.asset.repository.AssetSearchCriteria;
import com.sentinelai.backend.asset.service.AssetService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Asset Management CRUD + search/filter/pagination + stats.
 *
 * <p>All routes require a valid access token (they fall outside
 * {@code SecurityConstants.PUBLIC_ENDPOINTS}, so {@code SecurityConfig}'s
 * {@code anyRequest().authenticated()} applies). Mutating endpoints
 * additionally require the {@code write} permission; reads require {@code read} -
 * both granted via {@code UserRole}'s default permission set (Module 1's
 * {@code RoleDefaults}).</p>
 */
@RestController
@RequestMapping("/api/v1/assets")
@RequiredArgsConstructor
@Tag(name = "Assets", description = "Asset inventory: CRUD, search/filter, and statistics")
@SecurityRequirement(name = "bearerAuth")
public class AssetController {

    private final AssetService assetService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list assets", description = "Filter by type, status, criticality, and free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<AssetDto>>> search(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String criticality,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        AssetSearchCriteria criteria = AssetSearchCriteria.of(type, status, criticality, search);
        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);

        Page<AssetDto> result = assetService.search(criteria, pageable);
        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get asset inventory statistics")
    public ResponseEntity<ApiResponse<AssetStatsDto>> getStats() {
        return ApiResponseFactory.ok(assetService.getStats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single asset by id")
    public ResponseEntity<ApiResponse<AssetDto>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(assetService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Create a new asset")
    public ResponseEntity<ApiResponse<AssetDto>> create(@Valid @RequestBody CreateAssetRequest request) {
        return ApiResponseFactory.created(assetService.create(request), "Asset created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Update an existing asset", description = "Partial update - fields omitted from the body are left unchanged.")
    public ResponseEntity<ApiResponse<AssetDto>> update(@PathVariable String id, @Valid @RequestBody UpdateAssetRequest request) {
        return ApiResponseFactory.ok(assetService.update(id, request), "Asset updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete an asset", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        assetService.delete(id);
        return ApiResponseFactory.noContent("Asset deleted successfully");
    }

    @PostMapping("/reconcile-counters")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Reconcile asset vulnerability counters", description = "Server-side idempotent reconciliation of active vulnerability counts across all assets.")
    public ResponseEntity<ApiResponse<Void>> reconcileCounters() {
        assetService.reconcileCounters();
        return ApiResponseFactory.ok(null, "Asset vulnerability counters reconciled successfully");
    }
}
