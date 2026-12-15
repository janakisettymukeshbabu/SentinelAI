package com.sentinelai.backend.compliance.controller;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.compliance.dto.request.CreateAssessmentRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.service.ComplianceAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/compliance/assessments")
@RequiredArgsConstructor
@Tag(name = "Compliance Assessments", description = "Regulatory compliance assessments, audits, and tracking")
@SecurityRequirement(name = "bearerAuth")
public class ComplianceAssessmentController {

    private final ComplianceAssessmentService assessmentService;

    @PostMapping
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Create a new compliance assessment")
    public ResponseEntity<ApiResponse<ComplianceAssessmentResponse>> create(@Valid @RequestBody CreateAssessmentRequest request) {
        ComplianceAssessmentResponse response = assessmentService.create(request);
        return ApiResponseFactory.created(response, "Compliance assessment created successfully");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "List all compliance assessments, optionally filtered by framework")
    public ResponseEntity<ApiResponse<List<ComplianceAssessmentResponse>>> getAll(
            @RequestParam(required = false) String framework) {
        ComplianceFramework fw = null;
        if (framework != null && !framework.isBlank() && !framework.equalsIgnoreCase("all")) {
            try {
                fw = ComplianceFramework.fromValue(framework);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid compliance framework: " + framework);
            }
        }
        return ApiResponseFactory.ok(assessmentService.getAll(fw));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single compliance assessment by id")
    public ResponseEntity<ApiResponse<ComplianceAssessmentResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(assessmentService.getById(id));
    }

    @PostMapping("/{id}/recalculate-score")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Recalculate compliance score and statistics for an assessment")
    public ResponseEntity<ApiResponse<ComplianceAssessmentResponse>> recalculateScore(@PathVariable String id) {
        return ApiResponseFactory.ok(assessmentService.recalculateScore(id), "Compliance assessment score recalculated successfully");
    }
}
