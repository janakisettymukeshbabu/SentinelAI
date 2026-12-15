import { apiClient } from '@/lib/apiClient';
import { ApiResponse } from '@/types/common.types';

export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: string;
  status: string;
}

export const userService = {
  async getUsers(params?: { role?: string; status?: string; search?: string; page?: number; pageSize?: number }) {
    const { data } = await apiClient.get<ApiResponse<User[]>>('/api/v1/administration/users', { params });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  }
};
