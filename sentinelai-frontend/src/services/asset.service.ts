import { Asset, AssetStats } from '@/types/asset.types';
import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export const assetService = {
  async getAssets(params?: { type?: string; status?: string; criticality?: string; search?: string; page?: number; pageSize?: number; sortField?: string; sortDirection?: string }) {
    // If any filter is 'all', omit it from the params sent to the backend
    const apiParams: Record<string, string | number> = { ...params } as Record<string, string | number>;
    if (apiParams.type === 'all') delete apiParams.type;
    if (apiParams.status === 'all') delete apiParams.status;
    if (apiParams.criticality === 'all') delete apiParams.criticality;

    const { data } = await apiClient.get<ApiResponse<Asset[]>>('/api/v1/assets', { params: apiParams });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getAssetById(id: string) {
    const { data } = await apiClient.get<ApiResponse<Asset>>(`/api/v1/assets/${id}`);
    return data.data;
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<AssetStats>>('/api/v1/assets/stats');
    return data.data;
  },

  async createAsset(payload: Partial<Asset>) {
    const { data } = await apiClient.post<ApiResponse<Asset>>('/api/v1/assets', payload);
    return data.data;
  },

  async updateAsset(id: string, payload: Partial<Asset>) {
    const { data } = await apiClient.put<ApiResponse<Asset>>(`/api/v1/assets/${id}`, payload);
    return data.data;
  },

  async deleteAsset(id: string) {
    const { data } = await apiClient.delete<ApiResponse<void>>(`/api/v1/assets/${id}`);
    return data.data;
  },
};
