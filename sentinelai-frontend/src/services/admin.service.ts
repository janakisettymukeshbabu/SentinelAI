import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export interface AdminUser {
  id: string;
  name: string;
  email: string;
  role: string;
  department?: string;
  status: string;
  mfaEnabled: boolean;
  lastLogin?: string;
  permissions?: string[];
  createdAt?: string;
  [key: string]: unknown;
}

export interface UserManagementStats {
  total: number;
  active: number;
  inactive: number;
  locked: number;
  mfaEnabledPercent: number;
  admins: number;
}

export const adminService = {
  async searchUsers(params?: Record<string, string | number | boolean>) {
    const { data } = await apiClient.get<ApiResponse<AdminUser[]>>('/api/v1/administration/users', { params });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<UserManagementStats>>('/api/v1/administration/users/stats');
    return data.data;
  },

  async getUserById(id: string) {
    const { data } = await apiClient.get<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}`);
    return data.data;
  },

  async createUser(payload: Partial<AdminUser>) {
    const { data } = await apiClient.post<ApiResponse<AdminUser>>('/api/v1/administration/users', payload);
    return data.data;
  },

  async updateUser(id: string, payload: Partial<AdminUser>) {
    const { data } = await apiClient.put<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}`, payload);
    return data.data;
  },

  async deleteUser(id: string) {
    await apiClient.delete(`/api/v1/administration/users/${id}`);
  },

  async updateUserStatus(id: string, payload: { status: string; note?: string }) {
    const { data } = await apiClient.patch<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}/status`, payload);
    return data.data;
  },

  async enableUser(id: string) {
    const { data } = await apiClient.patch<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}/enable`);
    return data.data;
  },

  async disableUser(id: string) {
    const { data } = await apiClient.patch<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}/disable`);
    return data.data;
  },

  async changeUserRole(id: string, payload: { newRole: string; reason?: string }) {
    const { data } = await apiClient.patch<ApiResponse<AdminUser>>(`/api/v1/administration/users/${id}/role`, payload);
    return data.data;
  },

  async resetPassword(id: string) {
    const { data } = await apiClient.post<ApiResponse<void>>(`/api/v1/administration/users/${id}/reset-password`);
    return data.data;
  }
};
