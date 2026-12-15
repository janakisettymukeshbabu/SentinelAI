package com.sentinelai.backend.audit.controller;

import com.sentinelai.backend.audit.dto.request.AuditLogFilterRequest;
import com.sentinelai.backend.audit.dto.response.AuditLogResponse;
import com.sentinelai.backend.audit.dto.response.AuditStatisticsResponse;
import com.sentinelai.backend.audit.service.AuditLogService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Read-only audit trail query API - the trail itself is written exclusively
 * by {@code AuditLoggingAspect}; there is no create/update/delete endpoint
 * here by design. Every endpoint requires the {@code audit} permission
 * (Module 1's {@code Permission.AUDIT}), not just {@code read} - the audit
 * trail is more sensitive than ordinary read access.
 */
@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "Read-only query API over the platform's audit trail")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAuthority('audit')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping("/logs")
    @Operation(summary = "Search/list audit log entries",
            description = "Filter by user, action, resource, result, severity, a date range, and free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> search(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resource,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateTo,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        AuditLogFilterRequest filter = new AuditLogFilterRequest();
        filter.setUserId(userId);
        filter.setAction(action);
        filter.setResource(resource);
        filter.setResult(result);
        filter.setSeverity(severity);
        filter.setSearch(search);
        filter.setDateFrom(dateFrom);
        filter.setDateTo(dateTo);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<AuditLogResponse> results = auditLogService.search(filter, pageable);

        return ApiResponseFactory.paged(results.getContent(), results.getNumber(), results.getSize(), results.getTotalElements());
    }

    @GetMapping("/logs/stats")
    @Operation(summary = "Get audit trail KPI statistics for the last 24 hours")
    public ResponseEntity<ApiResponse<AuditStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(auditLogService.getStats());
    }

    @GetMapping("/logs/{id}")
    @Operation(summary = "Get a single audit log entry by id")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(auditLogService.getById(id));
    }
}
