package com.sentinelai.backend.compliance.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.compliance.dto.request.CreateGapRequest;
import com.sentinelai.backend.compliance.dto.request.GapFilterRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapStatusRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse;
import com.sentinelai.backend.compliance.service.ComplianceGapService;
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
 * Compliance Gap CRUD + status transitions + search/filter/pagination.
 * Creating/updating/resolving a gap automatically keeps the referenced
 * {@code ComplianceControl.gaps} list in sync - see
 * {@code ComplianceGapServiceImpl}.
 */
@RestController
@RequestMapping("/api/v1/compliance/gaps")
@RequiredArgsConstructor
@Tag(name = "Compliance Gaps", description = "Compliance gap CRUD, status transitions, and search/filter")
@SecurityRequirement(name = "bearerAuth")
public class ComplianceGapController {

    private final ComplianceGapService gapService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list compliance gaps",
            description = "Filter by framework, severity, status, and control id, plus free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<ComplianceGapResponse>>> search(
            @RequestParam(required = false) String framework,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String controlId,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        GapFilterRequest filter = new GapFilterRequest();
        filter.setFramework(framework);
        filter.setSeverity(severity);
        filter.setStatus(status);
        filter.setControlId(controlId);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<ComplianceGapResponse> result = gapService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single compliance gap by id")
    public ResponseEntity<ApiResponse<ComplianceGapResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(gapService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Record a new compliance gap", description = "Status is always OPEN on creation.")
    public ResponseEntity<ApiResponse<ComplianceGapResponse>> create(@Valid @RequestBody CreateGapRequest request) {
        return ApiResponseFactory.created(gapService.create(request), "Compliance gap created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Update an existing compliance gap",
            description = "Partial update - fields omitted from the body are left unchanged. Status is not changed here; use the dedicated endpoint.")
    public ResponseEntity<ApiResponse<ComplianceGapResponse>> update(@PathVariable String id,
                                                                      @Valid @RequestBody UpdateGapRequest request) {
        return ApiResponseFactory.ok(gapService.update(id, request), "Compliance gap updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete a compliance gap", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        gapService.delete(id);
        return ApiResponseFactory.noContent("Compliance gap deleted successfully");
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Transition a compliance gap's status")
    public ResponseEntity<ApiResponse<ComplianceGapResponse>> updateStatus(@PathVariable String id,
                                                                            @Valid @RequestBody UpdateGapStatusRequest request) {
        return ApiResponseFactory.ok(gapService.updateStatus(id, request), "Compliance gap status updated successfully");
    }
}
