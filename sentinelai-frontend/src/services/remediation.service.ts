import { RemediationTask, RemediationStats } from '@/types/remediation.types';
import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export interface RemediationFilterParams {
  status?: string;
  sourceEntityType?: string;
  assigneeId?: string;
  priority?: string;
  search?: string;
  page?: number;
  pageSize?: number;
  sortField?: string;
  sortDirection?: string;
}

export interface CreateRemediationTaskPayload {
  sourceEntityType: string;
  sourceEntityId: string;
  sourceEntityName?: string;
  primaryAssetId?: string;
  title: string;
  description?: string;
  priority: string;
  assigneeId: string;
  dueDate?: string;
}

export const remediationService = {
  async getTasks(params?: RemediationFilterParams) {
    const apiParams: Record<string, string | number | boolean> = { ...params } as Record<string, string | number | boolean>;
    if (apiParams.status === 'all') delete apiParams.status;
    if (apiParams.priority === 'all') delete apiParams.priority;
    if (apiParams.sourceEntityType === 'all') delete apiParams.sourceEntityType;

    const { data } = await apiClient.get<ApiResponse<RemediationTask[]>>('/api/v1/remediation/tasks', { params: apiParams });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getAssignedTasks(params?: { page?: number; pageSize?: number }) {
    const { data } = await apiClient.get<ApiResponse<RemediationTask[]>>('/api/v1/remediation/tasks/assigned', { params });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getTaskById(id: string) {
    const { data } = await apiClient.get<ApiResponse<RemediationTask>>(`/api/v1/remediation/tasks/${id}`);
    return data.data;
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<RemediationStats>>('/api/v1/remediation/tasks/stats');
    return data.data;
  },

  async createTask(payload: CreateRemediationTaskPayload) {
    const { data } = await apiClient.post<ApiResponse<RemediationTask>>('/api/v1/remediation/tasks', payload);
    return data.data;
  },

  async updateStatus(id: string, payload: { status: string; note?: string }) {
    const { data } = await apiClient.patch<ApiResponse<RemediationTask>>(`/api/v1/remediation/tasks/${id}/status`, payload);
    return data.data;
  },

  async resolveTask(id: string, resolutionSummary: string) {
    const { data } = await apiClient.patch<ApiResponse<RemediationTask>>(`/api/v1/remediation/tasks/${id}/resolve`, { resolutionSummary });
    return data.data;
  },

  async verifyTask(id: string, payload: { approved: boolean; verificationNotes: string }) {
    const { data } = await apiClient.patch<ApiResponse<RemediationTask>>(`/api/v1/remediation/tasks/${id}/verify`, payload);
    return data.data;
  },

  async closeTask(id: string) {
    const { data } = await apiClient.patch<ApiResponse<RemediationTask>>(`/api/v1/remediation/tasks/${id}/close`);
    return data.data;
  },

  async getSolvers(): Promise<Array<{ id: string; name: string; email: string; role?: string }>> {
    try {
      const { data } = await apiClient.get<ApiResponse<Array<{ id: string; name: string; email: string; role?: string }>>>('/api/v1/remediation/tasks/solvers');
      if (data?.data && data.data.length > 0) {
        return data.data;
      }
    } catch {
      // Fallback to administration users endpoint
    }
    try {
      const { data } = await apiClient.get<ApiResponse<any[]>>('/api/v1/administration/users', { params: { role: 'issue_solver' } });
      return data?.data || [];
    } catch {
      return [];
    }
  }
};
