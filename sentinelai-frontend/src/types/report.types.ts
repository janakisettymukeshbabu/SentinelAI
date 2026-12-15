import { TrendDirection } from './common.types';

export interface ReportKpi {
  id: string;
  label: string;
  value: string;
  trend?: TrendDirection;
  trendValue?: string;
  color?: 'primary' | 'secondary' | 'tertiary' | 'error' | 'success' | 'warning' | 'info' | 'default';
  description?: string;
}

export interface RiskDistributionSlice {
  name: string;
  value: number;
  color: string;
}

export interface PostureTrendPoint {
  name: string;
  score: number;
  compliance: number;
}

export interface ReportSummaryDto {
  securityScore: number;
  complianceScore: number;
  incidentsTotal: number;
  criticalVulnerabilities: number;
  avgResolutionTimeHours: number;
  threatsBlockedTotal: number;
  remediationTasksTotal: number;
  remediationTasksClosed: number;
  remediationTasksOverdue: number;
  complianceGapsTotal: number;
  complianceGapsResolved: number;
}

export interface CreateReportRequest {
  title: string;
  type: string; // 'weekly' | 'monthly' | 'quarterly' | 'semi_annual' | 'annual' | 'custom'
  periodLabel: string;
}

export interface Report {
  id: string;
  title: string;
  type: string;
  status: string;
  pages: number;
  generatedByName: string;
  periodLabel: string;
  generatedAt: string;
  summary?: ReportSummaryDto;
  failureReason?: string;
}

