import { SocStatistics, EventVolumePoint, ThreatTypeCount, SecurityEvent, UnifiedSocOverview } from '@/types/soc.types';
import { apiClient } from '@/lib/apiClient';

export const socService = {
  async getUnifiedOverview() {
    const response = await apiClient.get<{ data: UnifiedSocOverview }>('/api/v1/soc/overview');
    return response.data.data;
  },

  async getEvents(params?: { severity?: string; status?: string; threatType?: string; search?: string; page?: number; pageSize?: number; sortField?: string; sortDirection?: string }) {
    const cleanParams: Record<string, string | number> = {};
    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== 'all' && value !== '') {
          cleanParams[key] = value;
        }
      });
    }
    const response = await apiClient.get<{ data: SecurityEvent[], total?: number, pagination?: any }>('/api/v1/soc/events', { params: cleanParams });
    return {
      data: response.data.data ?? [],
      total: response.data.pagination?.total ?? response.data.total ?? (response.data.data?.length ?? 0)
    };
  },

  async getStats() {
    const response = await apiClient.get<{ data: SocStatistics }>('/api/v1/soc/stats');
    return response.data.data;
  },

  async getEventVolume() {
    const response = await apiClient.get<{ data: EventVolumePoint[] }>('/api/v1/soc/event-volume');
    return response.data.data ?? [];
  },

  async getTopThreatTypes() {
    const response = await apiClient.get<{ data: ThreatTypeCount[] }>('/api/v1/soc/top-threat-types');
    return response.data.data ?? [];
  }
};
