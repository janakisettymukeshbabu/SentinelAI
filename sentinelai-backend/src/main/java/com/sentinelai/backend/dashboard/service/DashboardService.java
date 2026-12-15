package com.sentinelai.backend.dashboard.service;

import com.sentinelai.backend.dashboard.dto.response.ComplianceByFrameworkPointResponse;
import com.sentinelai.backend.dashboard.dto.response.KpiMetricResponse;
import com.sentinelai.backend.dashboard.dto.response.RecentActivityItemResponse;
import com.sentinelai.backend.dashboard.dto.response.SecurityHealthScoreResponse;
import com.sentinelai.backend.dashboard.dto.response.SeverityDistributionPointResponse;
import com.sentinelai.backend.dashboard.dto.response.ThreatTrendPointResponse;

import java.util.List;

public interface DashboardService {

    List<KpiMetricResponse> getKpiMetrics();

    List<ThreatTrendPointResponse> getThreatTrend();

    List<SeverityDistributionPointResponse> getSeverityDistribution();

    List<ComplianceByFrameworkPointResponse> getComplianceByFramework();

    SecurityHealthScoreResponse getHealthScore();

    List<RecentActivityItemResponse> getRecentActivity();
}
