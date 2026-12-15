package com.sentinelai.backend.incident.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.incident.dto.request.AddIncidentNoteRequest;
import com.sentinelai.backend.incident.dto.request.AssignIncidentRequest;
import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.IncidentFilterRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentStatusRequest;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.dto.response.IncidentStatisticsResponse;
import com.sentinelai.backend.incident.service.IncidentService;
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
 * Incident Management CRUD + status/assignment transitions + search/filter/
 * pagination + stats.
 *
 * <p>All routes require a valid access token (they fall outside
 * {@code SecurityConstants.PUBLIC_ENDPOINTS}). Mutating endpoints require
 * {@code write}; reads require {@code read} - same permission convention
 * established by the Asset module. The authenticated caller's id (from
 * {@link Authentication#getName()}, populated by {@code JwtAuthenticationFilter})
 * is used as the reporter on creation and the actor on status/assignment
 * changes - never taken from the request body.</p>
 */
@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
@Tag(name = "Incidents", description = "Incident management: CRUD, status/assignment transitions, search/filter, and statistics")
@SecurityRequirement(name = "bearerAuth")
public class IncidentController {

    private final IncidentService incidentService;

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list incidents",
            description = "Filter by severity, status, category, assignee, and affected asset, plus free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> search(
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String assignee,
            @RequestParam(required = false) String affectedAsset,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection,
            Authentication authentication) {

        IncidentFilterRequest filter = new IncidentFilterRequest();
        filter.setSeverity(severity);
        filter.setStatus(status);
        filter.setCategory(category);
        filter.setAssignee(assignee);
        filter.setAffectedAsset(affectedAsset);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<IncidentResponse> result = incidentService.search(filter, pageable, authentication.getName());

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get incident statistics")
    public ResponseEntity<ApiResponse<IncidentStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(incidentService.getStats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single incident by id")
    public ResponseEntity<ApiResponse<IncidentResponse>> getById(@PathVariable String id, Authentication authentication) {
        return ApiResponseFactory.ok(incidentService.getById(id, authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Report a new incident",
            description = "Status is always OPEN on creation; the authenticated caller becomes the reporter.")
    public ResponseEntity<ApiResponse<IncidentResponse>> create(@Valid @RequestBody CreateIncidentRequest request,
                                                                 Authentication authentication) {
        IncidentResponse response = incidentService.create(request, authentication.getName());
        return ApiResponseFactory.created(response, "Incident created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Update an existing incident",
            description = "Partial update - fields omitted from the body are left unchanged. Status and assignee are not changed here; use the dedicated endpoints.")
    public ResponseEntity<ApiResponse<IncidentResponse>> update(@PathVariable String id,
                                                                 @Valid @RequestBody UpdateIncidentRequest request,
                                                                 Authentication authentication) {
        return ApiResponseFactory.ok(incidentService.update(id, request, authentication.getName()), "Incident updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Delete an incident", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id, Authentication authentication) {
        incidentService.delete(id, authentication.getName());
        return ApiResponseFactory.noContent("Incident deleted successfully");
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Transition an incident's status",
            description = "Automatically sets resolvedAt/closedAt and computes MTTR on resolution, and appends a timeline entry.")
    public ResponseEntity<ApiResponse<IncidentResponse>> updateStatus(@PathVariable String id,
                                                                       @Valid @RequestBody UpdateIncidentStatusRequest request,
                                                                       Authentication authentication) {
        IncidentResponse response = incidentService.updateStatus(id, request, authentication.getName());
        return ApiResponseFactory.ok(response, "Incident status updated successfully");
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Assign or unassign an incident",
            description = "Omit assigneeId (or send null) to unassign. Appends a timeline entry.")
    public ResponseEntity<ApiResponse<IncidentResponse>> assign(@PathVariable String id,
                                                                 @Valid @RequestBody AssignIncidentRequest request,
                                                                 Authentication authentication) {
        IncidentResponse response = incidentService.assign(id, request, authentication.getName());
        return ApiResponseFactory.ok(response, "Incident assignment updated successfully");
    }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Add a note to an incident", description = "Appends a new note and adds a timeline event.")
    public ResponseEntity<ApiResponse<IncidentResponse>> addNote(@PathVariable String id,
                                                                 @Valid @RequestBody AddIncidentNoteRequest request,
                                                                 Authentication authentication) {
        IncidentResponse response = incidentService.addNote(id, request, authentication.getName());
        return ApiResponseFactory.ok(response, "Note added successfully");
    }
}
