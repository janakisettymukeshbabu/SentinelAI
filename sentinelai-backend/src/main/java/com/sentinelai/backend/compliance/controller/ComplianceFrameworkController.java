package com.sentinelai.backend.compliance.controller;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.compliance.dto.request.UpdateNextAuditRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceFrameworkSummaryResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceStatisticsResponse;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.service.ComplianceFrameworkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Framework-level compliance summaries (computed live - see
 * {@code ComplianceFrameworkServiceImpl}) and overall compliance statistics.
 */
@RestController
@RequestMapping("/api/v1/compliance")
@RequiredArgsConstructor
@Tag(name = "Compliance Frameworks", description = "Per-framework compliance summaries and overall statistics")
@SecurityRequirement(name = "bearerAuth")
public class ComplianceFrameworkController {

    private final ComplianceFrameworkService frameworkService;

    @GetMapping("/frameworks")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a summary for every supported compliance framework",
            description = "One entry per framework (ISO27001, SOC2, NIST, GDPR, PCI_DSS, HIPAA, CIS, CMMC), computed live from its controls.")
    public ResponseEntity<ApiResponse<List<ComplianceFrameworkSummaryResponse>>> getAllSummaries() {
        return ApiResponseFactory.ok(frameworkService.getAllSummaries());
    }

    @GetMapping("/frameworks/{framework}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single framework's compliance summary")
    public ResponseEntity<ApiResponse<ComplianceFrameworkSummaryResponse>> getSummary(@PathVariable String framework) {
        return ApiResponseFactory.ok(frameworkService.getSummary(parseFramework(framework)));
    }

    @PutMapping("/frameworks/{framework}/next-audit")
    @PreAuthorize("hasAuthority('compliance')")
    @Operation(summary = "Set a framework's scheduled next-audit date",
            description = "The only genuinely settable field on a framework summary - every other field is computed from its controls.")
    public ResponseEntity<ApiResponse<ComplianceFrameworkSummaryResponse>> updateNextAudit(
            @PathVariable String framework, @Valid @RequestBody UpdateNextAuditRequest request) {
        ComplianceFrameworkSummaryResponse response = frameworkService.updateNextAudit(parseFramework(framework), request);
        return ApiResponseFactory.ok(response, "Next audit date updated successfully");
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get overall compliance statistics across every framework")
    public ResponseEntity<ApiResponse<ComplianceStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(frameworkService.getStats());
    }

    private ComplianceFramework parseFramework(String value) {
        try {
            return ComplianceFramework.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid framework: " + value);
        }
    }
}
