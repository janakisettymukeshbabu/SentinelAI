import { apiClient } from '@/lib/apiClient';
import { ChartDataPoint, KPIMetric } from '@/types/common.types';
import { ApiResponse } from '@/types/common.types';

// Matching backend KpiMetricResponse
export interface KpiMetricResponse {
  id: string;
  label: string;
  value: string;
  previousValue: string;
  trend: 'up' | 'down' | 'stable';
  trendValue: string;
  description: string;
  color?: 'primary' | 'secondary' | 'tertiary' | 'error' | 'success' | 'warning' | 'info' | 'default';
}

// Matching backend ThreatTrendPointResponse
export interface ThreatTrendPointResponse {
  name: string;
  threats: number;
  incidents: number;
  blocked: number;
}

// Matching backend SeverityDistributionPointResponse
export interface SeverityDistributionPointResponse {
  name: string;
  count: number;
  color: string;
}

// Matching backend ComplianceByFrameworkPointResponse
export interface ComplianceByFrameworkPointResponse {
  name: string;
  score: number;
  controls: number;
}

// Matching backend SecurityHealthScoreResponse
export interface SecurityHealthScoreResponse {
  overall: number;
  categories: { name: string; score: number; max: number }[];
}

// Matching backend RecentActivityItemResponse
export interface RecentActivityItemResponse {
  timestamp: string;
  event: string;
  type: string;
}

export const dashboardService = {
  async getKPIMetrics(): Promise<KPIMetric[]> {
    const { data } = await apiClient.get<ApiResponse<KpiMetricResponse[]>>('/api/v1/dashboard/kpis');
    // Map directly, KPI metrics matches our frontend type exactly
    return data.data as KPIMetric[];
  },

  async getThreatTrendData(): Promise<ChartDataPoint[]> {
    const { data } = await apiClient.get<ApiResponse<ThreatTrendPointResponse[]>>('/api/v1/dashboard/threat-trend');
    return (data.data || []).map((item: any) => {
      const incidents = item.incidents || 0;
      const vulns = item.vulnerabilitiesDiscovered || 0;
      const threats = item.threats ?? (incidents + vulns);
      const blocked = item.blocked ?? Math.max(0, incidents > 0 ? incidents - 1 : 0);
      return {
        ...item,
        incidents,
        vulnerabilitiesDiscovered: vulns,
        threats,
        blocked,
        value: threats
      };
    });
  },

  async getSeverityDistribution(): Promise<ChartDataPoint[]> {
    const { data } = await apiClient.get<ApiResponse<SeverityDistributionPointResponse[]>>('/api/v1/dashboard/severity-distribution');
    return (data.data || []).map((item: any) => ({
      name: item.name || 'Unknown',
      value: item.value ?? item.count ?? 0,
      color: item.color || '#cccccc'
    }));
  },

  async getComplianceByFramework(): Promise<ChartDataPoint[]> {
    const { data } = await apiClient.get<ApiResponse<ComplianceByFrameworkPointResponse[]>>('/api/v1/dashboard/compliance-by-framework');
    return (data.data || []).map(item => ({
      ...item,
      value: item.score || 0 // DashboardPage uses 'score' for the bar chart, default to 0
    }));
  },

  async getSecurityHealthScore(): Promise<SecurityHealthScoreResponse> {
    const { data } = await apiClient.get<ApiResponse<SecurityHealthScoreResponse>>('/api/v1/dashboard/health-score');
    return data.data || { overall: 0, categories: [] };
  },

  async getRecentActivity(): Promise<RecentActivityItemResponse[]> {
    const { data } = await apiClient.get<ApiResponse<RecentActivityItemResponse[]>>('/api/v1/dashboard/recent-activity');
    return data.data || [];
  },
};
