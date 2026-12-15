package com.sentinelai.backend.soc.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.soc.dto.request.CreateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.SecurityEventFilterRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventStatusRequest;
import com.sentinelai.backend.soc.dto.response.EventVolumePointResponse;
import com.sentinelai.backend.soc.dto.response.SecurityEventResponse;
import com.sentinelai.backend.soc.dto.response.SocStatisticsResponse;
import com.sentinelai.backend.soc.dto.response.ThreatTypeCountResponse;
import com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse;
import com.sentinelai.backend.soc.service.SecurityEventService;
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
 * SOC / Threat Operations - CRUD over {@code SecurityEvent} detections plus
 * status transitions, search/filter/pagination, and analytics (KPI stats,
 * hourly event volume, top threat types). Same permission/security
 * convention as every other business module: reads require {@code read},
 * mutations require {@code write}.
 */
@RestController
@RequestMapping("/api/v1/soc")
@RequiredArgsConstructor
@Tag(name = "SOC", description = "Security Operations Center: threat detection events, status workflow, and analytics")
@SecurityRequirement(name = "bearerAuth")
public class SecurityEventController {

    private final SecurityEventService securityEventService;

    @GetMapping("/events")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list security events",
            description = "Filter by severity, status, and threat type, plus free-text search (source IP/target/description); paginated and sortable.")
    public ResponseEntity<ApiResponse<List<SecurityEventResponse>>> search(
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String threatType,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        SecurityEventFilterRequest filter = new SecurityEventFilterRequest();
        filter.setSeverity(severity);
        filter.setStatus(status);
        filter.setThreatType(threatType);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<SecurityEventResponse> result = securityEventService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get unified SOC overview",
            description = "Aggregated operational metrics across Incidents, Vulnerabilities, Risks, Remediation Tasks, Compliance Gaps, and Security Events.")
    public ResponseEntity<ApiResponse<UnifiedSocOverviewResponse>> getUnifiedOverview() {
        return ApiResponseFactory.ok(securityEventService.getUnifiedOverview());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get SOC KPI statistics",
            description = "Real-computed analogs of the SOC dashboard's KPI tiles - see SocStatisticsResponse for exact definitions.")
    public ResponseEntity<ApiResponse<SocStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(securityEventService.getStats());
    }

    @GetMapping("/event-volume")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get hourly event volume for the last 12 hours",
            description = "events/anomalies/blocked counts per hour; anomalies are CRITICAL or HIGH severity events.")
    public ResponseEntity<ApiResponse<List<EventVolumePointResponse>>> getEventVolume() {
        return ApiResponseFactory.ok(securityEventService.getEventVolume());
    }

    @GetMapping("/top-threat-types")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get the top threat types by hit count over the last 30 days")
    public ResponseEntity<ApiResponse<List<ThreatTypeCountResponse>>> getTopThreatTypes() {
        return ApiResponseFactory.ok(securityEventService.getTopThreatTypes());
    }

    @GetMapping("/events/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single security event by id")
    public ResponseEntity<ApiResponse<SecurityEventResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(securityEventService.getById(id));
    }

    @PostMapping("/events")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Log a new security event", description = "Status is always NEW on creation.")
    public ResponseEntity<ApiResponse<SecurityEventResponse>> create(@Valid @RequestBody CreateSecurityEventRequest request) {
        return ApiResponseFactory.created(securityEventService.create(request), "Security event logged successfully");
    }

    @PutMapping("/events/{id}")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Update an existing security event",
            description = "Partial update - fields omitted from the body are left unchanged. Status is not changed here; use the dedicated endpoint.")
    public ResponseEntity<ApiResponse<SecurityEventResponse>> update(@PathVariable String id,
                                                                      @Valid @RequestBody UpdateSecurityEventRequest request) {
        return ApiResponseFactory.ok(securityEventService.update(id, request), "Security event updated successfully");
    }

    @DeleteMapping("/events/{id}")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Delete a security event", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        securityEventService.delete(id);
        return ApiResponseFactory.noContent("Security event deleted successfully");
    }

    @PatchMapping("/events/{id}/status")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Transition a security event's status",
            description = "Automatically sets/clears resolvedAt as the status enters or leaves a terminal state (blocked/resolved/false_positive).")
    public ResponseEntity<ApiResponse<SecurityEventResponse>> updateStatus(@PathVariable String id,
                                                                            @Valid @RequestBody UpdateSecurityEventStatusRequest request) {
        return ApiResponseFactory.ok(securityEventService.updateStatus(id, request), "Security event status updated successfully");
    }
}
