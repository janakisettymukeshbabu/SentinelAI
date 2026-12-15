import { Incident, IncidentStats } from '@/types/incident.types';
import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export const incidentService = {
  async getIncidents(params?: { status?: string; severity?: string; assigned?: boolean; search?: string; page?: number; pageSize?: number }) {
    // If status or severity is 'all', omit them from the params sent to the backend
    const apiParams: Record<string, string | number | boolean> = { ...params } as Record<string, string | number | boolean>;
    if (apiParams.status === 'all') delete apiParams.status;
    if (apiParams.severity === 'all') delete apiParams.severity;

    const { data } = await apiClient.get<ApiResponse<Incident[]>>('/api/v1/incidents', { params: apiParams });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getIncidentById(id: string) {
    const { data } = await apiClient.get<ApiResponse<Incident>>(`/api/v1/incidents/${id}`);
    return data.data;
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<IncidentStats>>('/api/v1/incidents/stats');
    return data.data;
  },

  async createIncident(payload: Partial<Incident>) {
    const { data } = await apiClient.post<ApiResponse<Incident>>('/api/v1/incidents', payload);
    return data.data;
  },

  async updateIncident(id: string, payload: Partial<Incident>) {
    const { data } = await apiClient.put<ApiResponse<Incident>>(`/api/v1/incidents/${id}`, payload);
    return data.data;
  },

  async updateIncidentStatus(id: string, payload: { status: string; note?: string }) {
    const { data } = await apiClient.patch<ApiResponse<Incident>>(`/api/v1/incidents/${id}/status`, payload);
    return data.data;
  },

  async assignIncident(id: string, assigneeId: string | null) {
    const { data } = await apiClient.patch<ApiResponse<Incident>>(`/api/v1/incidents/${id}/assign`, { assigneeId });
    return data.data;
  },

  async addIncidentNote(id: string, content: string) {
    const { data } = await apiClient.post<ApiResponse<Incident>>(`/api/v1/incidents/${id}/notes`, { content });
    return data.data;
  },

  async deleteIncident(id: string) {
    const { data } = await apiClient.delete<ApiResponse<void>>(`/api/v1/incidents/${id}`);
    return data.data;
  }
};
