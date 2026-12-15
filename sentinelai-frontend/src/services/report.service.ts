import { ReportKpi, RiskDistributionSlice, PostureTrendPoint, Report, CreateReportRequest } from '@/types/report.types';
import { apiClient } from '@/lib/apiClient';

export const reportService = {
  async generateReport(data: CreateReportRequest) {
    const response = await apiClient.post<{ data: Report }>('/api/v1/reporting/reports', data);
    return response.data.data;
  },

  async getReportById(id: string) {
    const response = await apiClient.get<{ data: Report }>(`/api/v1/reporting/reports/${id}`);
    return response.data.data;
  },

  async getReports(params?: { type?: string; status?: string; search?: string; page?: number; pageSize?: number; sortField?: string; sortDirection?: string }) {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const response = await apiClient.get<{ data: Report[], total: number }>('/api/v1/reporting/reports', { params: cleanParams });
    return response.data;
  },

  async getKpis() {
    const response = await apiClient.get<{ data: ReportKpi[] }>('/api/v1/reporting/kpis');
    return response.data.data;
  },

  async getRiskDistribution() {
    const response = await apiClient.get<{ data: RiskDistributionSlice[] }>('/api/v1/reporting/risk-distribution');
    return response.data.data;
  },

  async getPostureTrend() {
    const response = await apiClient.get<{ data: PostureTrendPoint[] }>('/api/v1/reporting/posture-trend');
    return response.data.data;
  },

  async deleteReport(id: string) {
    const response = await apiClient.delete(`/api/v1/reporting/reports/${id}`);
    return response.data;
  },

  async exportReportsCsv(params?: { type?: string; status?: string; search?: string; sortField?: string; sortDirection?: string }) {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const response = await apiClient.get('/api/v1/reporting/reports/export/csv', {
      params: cleanParams,
      responseType: 'blob', // Important for file download
    });
    
    // Create a download link
    const url = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', 'sentinelai-report.csv');
    document.body.appendChild(link);
    link.click();
    link.parentNode?.removeChild(link);
    window.URL.revokeObjectURL(url);
  }
};
