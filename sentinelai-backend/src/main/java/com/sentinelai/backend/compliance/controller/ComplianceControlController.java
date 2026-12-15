package com.sentinelai.backend.compliance.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.compliance.dto.request.ControlFilterRequest;
import com.sentinelai.backend.compliance.dto.request.CreateControlRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import com.sentinelai.backend.compliance.service.ComplianceControlService;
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
 * Compliance Control CRUD + search/filter/pagination. Same permission/
 * security convention as every other business module: reads require
 * {@code read}, mutations require {@code write}.
 */
@RestController
@RequestMapping("/api/v1/compliance/controls")
@RequiredArgsConstructor
@Tag(name = "Compliance Controls", description = "Compliance control CRUD, evidence, and search/filter")
@SecurityRequirement(name = "bearerAuth")
public class ComplianceControlController {

    private final ComplianceControlService controlService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list compliance controls",
            description = "Filter by framework, status, and category, plus free-text search (title/control id); paginated and sortable.")
    public ResponseEntity<ApiResponse<List<ComplianceControlResponse>>> search(
            @RequestParam(required = false) String framework,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        ControlFilterRequest filter = new ControlFilterRequest();
        filter.setFramework(framework);
        filter.setStatus(status);
        filter.setCategory(category);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<ComplianceControlResponse> result = controlService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single compliance control by id")
    public ResponseEntity<ApiResponse<ComplianceControlResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(controlService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Create a new compliance control",
            description = "score defaults from status (100 implemented, 50 partial, 0 not_implemented, null not_applicable) when omitted.")
    public ResponseEntity<ApiResponse<ComplianceControlResponse>> create(@Valid @RequestBody CreateControlRequest request) {
        return ApiResponseFactory.created(controlService.create(request), "Compliance control created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Update an existing compliance control",
            description = "Partial update - fields omitted from the body are left unchanged.")
    public ResponseEntity<ApiResponse<ComplianceControlResponse>> update(@PathVariable String id,
                                                                          @Valid @RequestBody UpdateControlRequest request) {
        return ApiResponseFactory.ok(controlService.update(id, request), "Compliance control updated successfully");
    }

    @PostMapping("/{id}/evaluate")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Evaluate compliance control",
            description = "Evaluates control status, auto-creates compliance gap if failed, and triggers assessment score recalculation.")
    public ResponseEntity<ApiResponse<ComplianceControlResponse>> evaluate(
            @PathVariable String id,
            @Valid @RequestBody com.sentinelai.backend.compliance.dto.request.EvaluateControlRequest request,
            org.springframework.security.core.Authentication authentication) {
        String actorId = authentication != null ? authentication.getName() : null;
        return ApiResponseFactory.ok(controlService.evaluate(id, request, actorId), "Compliance control evaluated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete a compliance control", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        controlService.delete(id);
        return ApiResponseFactory.noContent("Compliance control deleted successfully");
    }
}
