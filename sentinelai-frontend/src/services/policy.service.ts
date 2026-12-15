import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export interface Policy {
  id: string;
  title: string;
  category: string;
  version: string;
  status: string;
  owner: string;
  lastReviewed: string;
  nextReview: string;
  description?: string;
  content?: string;
  [key: string]: unknown;
}

export interface PolicyStats {
  total: number;
  active: number;
  review: number;
  draft: number;
  overdue: number;
}

export const policyService = {
  async getPolicies(params?: Record<string, string | number | boolean>) {
    const { data } = await apiClient.get<ApiResponse<Policy[]>>('/api/v1/governance/policies', { params });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getPolicyById(id: string) {
    const { data } = await apiClient.get<ApiResponse<Policy>>(`/api/v1/governance/policies/${id}`);
    return data.data;
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<PolicyStats>>('/api/v1/governance/policies/stats');
    return data.data;
  },

  async createPolicy(payload: Partial<Policy>) {
    const { data } = await apiClient.post<ApiResponse<Policy>>('/api/v1/governance/policies', payload);
    return data.data;
  },

  async updatePolicy(id: string, payload: Partial<Policy>) {
    const { data } = await apiClient.put<ApiResponse<Policy>>(`/api/v1/governance/policies/${id}`, payload);
    return data.data;
  },

  async updatePolicyStatus(id: string, payload: { status: string; note?: string }) {
    const { data } = await apiClient.patch<ApiResponse<Policy>>(`/api/v1/governance/policies/${id}/status`, payload);
    return data.data;
  },

  async deletePolicy(id: string) {
    await apiClient.delete(`/api/v1/governance/policies/${id}`);
  }
};
