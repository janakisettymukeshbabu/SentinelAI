package com.sentinelai.backend.ioc.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.service.IocInvestigationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ioc/investigations")
@RequiredArgsConstructor
@Tag(name = "IOC Investigations", description = "Phishing & Suspicious IOC investigation, urlscan.io scanning, deterministic risk engine, and AI assessment")
@SecurityRequirement(name = "bearerAuth")
public class IocInvestigationController {

    private final IocInvestigationService investigationService;

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Submit and run an IOC investigation",
            description = "Submits a suspicious URL/IOC attached to an incident for threat scanning, deterministic risk scoring, and AI threat analysis.")
    public ResponseEntity<ApiResponse<IocInvestigationResponse>> createInvestigation(
            @Valid @RequestBody CreateIocInvestigationRequest request,
            Authentication authentication) {
        IocInvestigationResponse response = investigationService.createInvestigation(request, authentication.getName());
        return ApiResponseFactory.created(response, "IOC investigation completed successfully.");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "Get an IOC investigation by ID",
            description = "Retrieves investigation status, security evidence, deterministic risk verdict, and AI assessment.")
    public ResponseEntity<ApiResponse<IocInvestigationResponse>> getById(
            @PathVariable String id,
            Authentication authentication) {
        IocInvestigationResponse response = investigationService.getInvestigationById(id, authentication.getName());
        return ApiResponseFactory.ok(response);
    }

    @GetMapping("/incident/{incidentId}")
    @PreAuthorize("hasAuthority('read') and !hasRole('EMPLOYEE')")
    @Operation(summary = "List all IOC investigations for an incident",
            description = "Lists all historical IOC investigation reports attached to the specified incident.")
    public ResponseEntity<ApiResponse<List<IocInvestigationResponse>>> getByIncidentId(
            @PathVariable String incidentId,
            Authentication authentication) {
        List<IocInvestigationResponse> response = investigationService.getInvestigationsByIncidentId(incidentId, authentication.getName());
        return ApiResponseFactory.ok(response);
    }
}
