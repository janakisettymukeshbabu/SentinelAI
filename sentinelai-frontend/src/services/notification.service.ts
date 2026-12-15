import { apiClient } from '@/lib/apiClient';
import { Notification, NotificationQueryParams } from '@/types/notification.types';

export interface PagedNotifications {
  data: Notification[];
  pagination: {
    page: number;
    pageSize: number;
    total: number;
  };
}

export const notificationService = {
  async getNotifications(params?: NotificationQueryParams): Promise<PagedNotifications> {
    const response = await apiClient.get<PagedNotifications>('/api/v1/notifications', { params });
    return {
      data: response.data?.data ?? [],
      pagination: response.data?.pagination ?? {
        page: params?.page ?? 0,
        pageSize: params?.pageSize ?? 10,
        total: (response.data?.data ?? []).length,
      },
    };
  },

  async getUnreadCount(): Promise<number> {
    try {
      const response = await apiClient.get<{ data: number }>('/api/v1/notifications/unread-count');
      if (typeof response.data?.data === 'number') {
        return response.data.data;
      }
    } catch {
      // Graceful fallback to unreadOnly query
      const fallback = await apiClient.get<PagedNotifications>('/api/v1/notifications', {
        params: { unreadOnly: true, pageSize: 1 },
      });
      return fallback.data?.pagination?.total ?? 0;
    }
    return 0;
  },

  async markAsRead(id: string): Promise<void> {
    await apiClient.patch(`/api/v1/notifications/${id}/read`);
  },

  async markAllAsRead(): Promise<void> {
    await apiClient.patch('/api/v1/notifications/read-all');
  },
};
