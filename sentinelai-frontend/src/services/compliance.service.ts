import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';
import { ComplianceGap, ComplianceAssessment, ComplianceControl } from '@/types/compliance.types';

export interface ComplianceStats {
  overallScore: number;
  compliantControls: number;
  totalControls: number;
  frameworks: number;
  criticalGaps: number;
  evidencePending: number;
  nextAudit: string | null;
}

export interface ComplianceFrameworkSummary {
  framework: string;
  displayName: string;
  status: string;
  score: number;
  totalControls: number;
  implementedControls: number;
  partialControls: number;
  gapControls: number;
  lastAssessed: string | null;
  nextAudit: string | null;
  icon: string;
}

export type { ComplianceGap } from '@/types/compliance.types';

export const complianceService = {
  async getStats(): Promise<ComplianceStats> {
    const { data } = await apiClient.get<ApiResponse<ComplianceStats>>('/api/v1/compliance/stats');
    return data.data;
  },

  async getAllSummaries(): Promise<ComplianceFrameworkSummary[]> {
    const { data } = await apiClient.get<ApiResponse<ComplianceFrameworkSummary[]>>('/api/v1/compliance/frameworks');
    return data.data;
  },

  async getRecentGaps(pageSize = 4): Promise<ComplianceGap[]> {
    const { data } = await apiClient.get<ApiResponse<ComplianceGap[]>>('/api/v1/compliance/gaps', {
      params: { page: 0, pageSize, sortField: 'createdAt', sortDirection: 'desc' }
    });
    return data.data ?? [];
  },

  async getGaps(params?: { framework?: string; severity?: string; status?: string; controlId?: string; search?: string; page?: number; pageSize?: number }): Promise<{ data: ComplianceGap[]; total: number }> {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const { data } = await apiClient.get<ApiResponse<ComplianceGap[]>>('/api/v1/compliance/gaps', { params: cleanParams });
    return {
      data: data.data ?? [],
      total: data.pagination?.total ?? (data.data?.length ?? 0)
    };
  },

  async getAssessments(framework?: string): Promise<import('@/types/compliance.types').ComplianceAssessment[]> {
    const params = framework && framework !== 'all' ? { framework } : undefined;
    const { data } = await apiClient.get<ApiResponse<import('@/types/compliance.types').ComplianceAssessment[]>>('/api/v1/compliance/assessments', { params });
    return data.data ?? [];
  },

  async getAssessmentById(id: string): Promise<import('@/types/compliance.types').ComplianceAssessment> {
    const { data } = await apiClient.get<ApiResponse<import('@/types/compliance.types').ComplianceAssessment>>(`/api/v1/compliance/assessments/${id}`);
    return data.data;
  },

  async recalculateAssessmentScore(id: string): Promise<import('@/types/compliance.types').ComplianceAssessment> {
    const { data } = await apiClient.post<ApiResponse<import('@/types/compliance.types').ComplianceAssessment>>(`/api/v1/compliance/assessments/${id}/recalculate-score`);
    return data.data;
  },

  async createAssessment(payload: { name: string; framework: string; description?: string; leadAssessor?: string; leadAssessorUserId?: string; targetDate?: string }): Promise<import('@/types/compliance.types').ComplianceAssessment> {
    const { data } = await apiClient.post<ApiResponse<import('@/types/compliance.types').ComplianceAssessment>>('/api/v1/compliance/assessments', payload);
    return data.data;
  },

  async getControls(params?: { framework?: string; status?: string; category?: string; search?: string; page?: number; pageSize?: number }): Promise<{ data: import('@/types/compliance.types').ComplianceControl[]; total: number }> {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const { data } = await apiClient.get<ApiResponse<import('@/types/compliance.types').ComplianceControl[]>>('/api/v1/compliance/controls', { params: cleanParams });
    return {
      data: data.data ?? [],
      total: data.pagination?.total ?? (data.data?.length ?? 0)
    };
  },

  async getControlById(id: string): Promise<import('@/types/compliance.types').ComplianceControl> {
    const { data } = await apiClient.get<ApiResponse<import('@/types/compliance.types').ComplianceControl>>(`/api/v1/compliance/controls/${id}`);
    return data.data;
  },

  async createControl(payload: Partial<import('@/types/compliance.types').ComplianceControl>): Promise<import('@/types/compliance.types').ComplianceControl> {
    const { data } = await apiClient.post<ApiResponse<import('@/types/compliance.types').ComplianceControl>>('/api/v1/compliance/controls', payload);
    return data.data;
  },

  async evaluateControl(id: string, payload: {
    status: string;
    assessmentId?: string;
    notes?: string;
    remediationPlan?: string;
    gapTitle?: string;
    gapDescription?: string;
    gapSeverity?: string;
    dueDate?: string;
    owner?: string;
  }): Promise<import('@/types/compliance.types').ComplianceControl> {
    const { data } = await apiClient.post<ApiResponse<import('@/types/compliance.types').ComplianceControl>>(`/api/v1/compliance/controls/${id}/evaluate`, payload);
    return data.data;
  },

  async getGapById(id: string): Promise<import('@/types/compliance.types').ComplianceGap> {
    const { data } = await apiClient.get<ApiResponse<import('@/types/compliance.types').ComplianceGap>>(`/api/v1/compliance/gaps/${id}`);
    return data.data;
  },

  async createGap(payload: Partial<import('@/types/compliance.types').ComplianceGap>): Promise<import('@/types/compliance.types').ComplianceGap> {
    const { data } = await apiClient.post<ApiResponse<import('@/types/compliance.types').ComplianceGap>>('/api/v1/compliance/gaps', payload);
    return data.data;
  },

  async updateGap(id: string, payload: Partial<import('@/types/compliance.types').ComplianceGap>): Promise<import('@/types/compliance.types').ComplianceGap> {
    const { data } = await apiClient.put<ApiResponse<import('@/types/compliance.types').ComplianceGap>>(`/api/v1/compliance/gaps/${id}`, payload);
    return data.data;
  }
};
