import { ApiResponse } from '@/types/common.types';
import { apiClient } from '@/lib/apiClient';

export interface AuditLog {
  id: string;
  timestamp: string;
  user: string;
  action: string;
  resource: string;
  ip: string;
  result: string;
  severity: string;
  entityType?: string;
  entityId?: string;
  details?: string;
  [key: string]: unknown;
}

export interface AuditStats {
  totalEvents24h: number;
  activeUsers: number;
  authFailures: number;
  suspicious: number;
}

export interface AuditLogFilterParams {
  userId?: string;
  action?: string;
  resource?: string;
  result?: string;
  severity?: string;
  search?: string;
  dateFrom?: string; // ISO string
  dateTo?: string; // ISO string
  page?: number;
  pageSize?: number;
  sortField?: string;
  sortDirection?: 'asc' | 'desc';
}

export const auditService = {
  async searchLogs(params?: AuditLogFilterParams) {
    const { data } = await apiClient.get<ApiResponse<AuditLog[]>>('/api/v1/audit/logs', { params });
    return { data: data.data, total: data.pagination?.total ?? 0 };
  },

  async getStats() {
    const { data } = await apiClient.get<ApiResponse<AuditStats>>('/api/v1/audit/logs/stats');
    return data.data;
  },

  async getLogById(id: string) {
    const { data } = await apiClient.get<ApiResponse<AuditLog>>(`/api/v1/audit/logs/${id}`);
    return data.data;
  }
};
