package com.sentinelai.backend.reporting.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.reporting.dto.request.CreateReportRequest;
import com.sentinelai.backend.reporting.dto.request.ReportFilterRequest;
import com.sentinelai.backend.reporting.dto.response.PostureTrendPointResponse;
import com.sentinelai.backend.reporting.dto.response.ReportKpiResponse;
import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.dto.response.RiskDistributionSliceResponse;
import com.sentinelai.backend.reporting.service.ReportService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Executive/Board Reporting - synchronous report generation (with a real,
 * computed cross-module summary snapshot), search/filter/pagination, and
 * the analytics feeding {@code ExecutiveReportsPage.tsx}'s KPI tiles and
 * charts. Same permission/security convention as every other business
 * module: reads require {@code read}, mutations require {@code write}.
 */
@RestController
@RequestMapping("/api/v1/reporting")
@RequiredArgsConstructor
@Tag(name = "Reporting", description = "Executive/board reporting: report generation, library, and cross-module analytics")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Search/list generated reports",
            description = "Filter by type and status, plus free-text search (title/period); paginated and sortable.")
    public ResponseEntity<ApiResponse<List<ReportResponse>>> search(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        ReportFilterRequest filter = new ReportFilterRequest();
        filter.setType(type);
        filter.setStatus(status);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<ReportResponse> result = reportService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/kpis")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get the executive KPI tiles", description = "Real-computed cross-module snapshot, not tied to any specific generated report.")
    public ResponseEntity<ApiResponse<List<ReportKpiResponse>>> getKpis() {
        return ApiResponseFactory.ok(reportService.getKpis());
    }

    @GetMapping("/risk-distribution")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get current risk distribution by category")
    public ResponseEntity<ApiResponse<List<RiskDistributionSliceResponse>>> getRiskDistribution() {
        return ApiResponseFactory.ok(reportService.getRiskDistribution());
    }

    @GetMapping("/posture-trend")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get the security posture trend across previously-generated reports",
            description = "Built from real historical report summary snapshots - length depends on how many completed reports exist.")
    public ResponseEntity<ApiResponse<List<PostureTrendPointResponse>>> getPostureTrend() {
        return ApiResponseFactory.ok(reportService.getPostureTrend());
    }

    @GetMapping("/reports/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single generated report by id")
    public ResponseEntity<ApiResponse<ReportResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(reportService.getById(id));
    }

    @PostMapping("/reports")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Generate a new report",
            description = "Synchronous - the report is COMPLETED or FAILED by the time this call returns, with a real computed summary snapshot.")
    public ResponseEntity<ApiResponse<ReportResponse>> generate(@Valid @RequestBody CreateReportRequest request,
                                                                 Authentication authentication) {
        ReportResponse response = reportService.generate(request, authentication.getName());
        return ApiResponseFactory.created(response, "Report generated successfully");
    }

    @DeleteMapping("/reports/{id}")
    @PreAuthorize("hasAuthority('write') and !hasRole('EMPLOYEE') and !hasRole('ISSUE_SOLVER')")
    @Operation(summary = "Delete a report", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        reportService.delete(id);
        return ApiResponseFactory.noContent("Report deleted successfully");
    }

    @GetMapping("/reports/export/csv")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Export reports as CSV", description = "Exports the fully filtered dataset as a CSV file attachment, bypassing pagination.")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        ReportFilterRequest filter = new ReportFilterRequest();
        filter.setType(type);
        filter.setStatus(status);
        filter.setSearch(search);

        // Fetch all elements for export
        Pageable unpaged = PageRequestUtils.of(0, Integer.MAX_VALUE, sortField, sortDirection);
        Page<ReportResponse> result = reportService.search(filter, unpaged);

        StringBuilder csv = new StringBuilder();
        csv.append("Report ID,Title,Type,Status,Period,Generated By,Generated At\n");
        for (ReportResponse r : result.getContent()) {
            csv.append(String.format("%s,%s,%s,%s,%s,%s,%s\n",
                    escapeCsv(r.getId()),
                    escapeCsv(r.getTitle()),
                    escapeCsv(r.getType()),
                    escapeCsv(r.getStatus()),
                    r.getPeriodLabel() != null ? r.getPeriodLabel() : "",
                    r.getGeneratedByName() != null ? r.getGeneratedByName() : "",
                    r.getGeneratedAt() != null ? r.getGeneratedAt() : ""
            ));
        }

        byte[] bytes = csv.toString().getBytes();
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.set("Content-Type", "text/csv");
        headers.set("Content-Disposition", "attachment; filename=\"sentinelai-report.csv\"");

        return new ResponseEntity<>(bytes, headers, org.springframework.http.HttpStatus.OK);
    }

    private String escapeCsv(String data) {
        if (data == null) return "";
        String escaped = data.replaceAll("\\R", " ");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("'")) {
            escaped = escaped.replace("\"", "\"\"");
            escaped = "\"" + escaped + "\"";
        }
        return escaped;
    }
}
