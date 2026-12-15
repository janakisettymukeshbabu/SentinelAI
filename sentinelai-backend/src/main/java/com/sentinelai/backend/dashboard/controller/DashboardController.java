package com.sentinelai.backend.dashboard.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.dashboard.dto.response.ComplianceByFrameworkPointResponse;
import com.sentinelai.backend.dashboard.dto.response.KpiMetricResponse;
import com.sentinelai.backend.dashboard.dto.response.RecentActivityItemResponse;
import com.sentinelai.backend.dashboard.dto.response.SecurityHealthScoreResponse;
import com.sentinelai.backend.dashboard.dto.response.SeverityDistributionPointResponse;
import com.sentinelai.backend.dashboard.dto.response.ThreatTrendPointResponse;
import com.sentinelai.backend.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Executive/overview dashboard - read-only aggregation endpoints matching
 * the frontend's {@code dashboardService} exactly (see
 * {@code src/services/dashboard.service.ts}). Every endpoint here reads
 * from Modules 1-6; this module owns no data of its own.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Cross-module KPIs, trends, and summary analytics for the executive dashboard")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAuthority('read')")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/kpis")
    @Operation(summary = "Get headline KPI metrics")
    public ResponseEntity<ApiResponse<List<KpiMetricResponse>>> getKpis() {
        return ApiResponseFactory.ok(dashboardService.getKpiMetrics());
    }

    @GetMapping("/threat-trend")
    @Operation(summary = "Get monthly incident/vulnerability trend",
            description = "Last 7 calendar months of incidents reported and vulnerabilities discovered.")
    public ResponseEntity<ApiResponse<List<ThreatTrendPointResponse>>> getThreatTrend() {
        return ApiResponseFactory.ok(dashboardService.getThreatTrend());
    }

    @GetMapping("/severity-distribution")
    @Operation(summary = "Get combined incident/vulnerability severity distribution")
    public ResponseEntity<ApiResponse<List<SeverityDistributionPointResponse>>> getSeverityDistribution() {
        return ApiResponseFactory.ok(dashboardService.getSeverityDistribution());
    }

    @GetMapping("/compliance-by-framework")
    @Operation(summary = "Get compliance score and control count per framework")
    public ResponseEntity<ApiResponse<List<ComplianceByFrameworkPointResponse>>> getComplianceByFramework() {
        return ApiResponseFactory.ok(dashboardService.getComplianceByFramework());
    }

    @GetMapping("/health-score")
    @Operation(summary = "Get the overall security health score and its category breakdown")
    public ResponseEntity<ApiResponse<SecurityHealthScoreResponse>> getHealthScore() {
        return ApiResponseFactory.ok(dashboardService.getHealthScore());
    }

    @GetMapping("/recent-activity")
    @Operation(summary = "Get the most recent cross-module activity feed")
    public ResponseEntity<ApiResponse<List<RecentActivityItemResponse>>> getRecentActivity() {
        return ApiResponseFactory.ok(dashboardService.getRecentActivity());
    }
}
