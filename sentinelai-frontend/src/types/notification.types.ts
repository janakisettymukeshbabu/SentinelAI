export type NotificationType =
  | 'INCIDENT_CREATED'
  | 'INCIDENT_ASSIGNED'
  | 'INCIDENT_REASSIGNED'
  | 'STATUS_CHANGED'
  | 'COMMENT_ADDED'
  | 'INCIDENT_RESOLVED'
  | 'INCIDENT_CLOSED'
  | string;

export interface Notification {
  id: string;
  recipientUserId: string;
  type: NotificationType;
  title: string;
  message: string;
  incidentId?: string;
  read: boolean;
  metadata?: Record<string, string>;
  createdAt: string;
}

export type NotificationCategory = 'ALL' | 'INCIDENTS' | 'SYSTEM' | 'SECURITY' | 'POLICY' | 'OTHER';

export interface NotificationQueryParams {
  unreadOnly?: boolean;
  page?: number;
  pageSize?: number;
}
