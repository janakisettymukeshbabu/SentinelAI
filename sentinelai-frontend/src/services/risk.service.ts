import { apiClient } from '@/lib/apiClient';

export interface RiskTreatment {
  type: string;
  description: string;
  status: string;
  targetDate?: string;
}

export interface Risk {
  id: string;
  title: string;
  description: string;
  category: string;
  status: string;
  level: string;
  likelihood: number;
  impact: number;
  riskScore: number;
  residualRisk: number | null;
  owner: string;
  department: string;
  tags: string[];
  affectedAssets: string[];
  treatments?: RiskTreatment[];
  identifiedAt: string;
  reviewDate: string;
  updatedAt: string;
}

export interface RiskStats {
  total: number;
  critical: number;
  high: number;
  medium: number;
  low: number;
  treated: number;
  accepted: number;
  avgRiskScore: number;
}

export interface RiskMatrixCell {
  likelihood: number;
  impact: number;
  count: number;
  level: string;
  risks: string[];
}

export const riskService = {
  async getRisks(params?: { category?: string; status?: string; level?: string; owner?: string; affectedAsset?: string; search?: string; page?: number; pageSize?: number; sortField?: string; sortDirection?: string }) {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const response = await apiClient.get<{ data: Risk[], total: number }>('/api/v1/risks', { params: cleanParams });
    return response.data;
  },

  async getRiskById(id: string) {
    const response = await apiClient.get<{ data: Risk }>(`/api/v1/risks/${id}`);
    return response.data.data;
  },

  async getStats() {
    const response = await apiClient.get<{ data: RiskStats }>('/api/v1/risks/stats');
    return response.data.data;
  },

  async getMatrix() {
    const response = await apiClient.get<{ data: RiskMatrixCell[] }>('/api/v1/risks/matrix');
    return response.data.data;
  },

  async createRisk(payload: Partial<Risk>) {
    const response = await apiClient.post<{ data: Risk }>('/api/v1/risks', payload);
    return response.data.data;
  },

  async updateRisk(id: string, payload: Partial<Risk>) {
    const response = await apiClient.put<{ data: Risk }>(`/api/v1/risks/${id}`, payload);
    return response.data.data;
  },

  async deleteRisk(id: string) {
    await apiClient.delete(`/api/v1/risks/${id}`);
  },

  async updateRiskStatus(id: string, status: string, note?: string) {
    const response = await apiClient.patch<{ data: Risk }>(`/api/v1/risks/${id}/status`, { status, note });
    return response.data.data;
  }
};
