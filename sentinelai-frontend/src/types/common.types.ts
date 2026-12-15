// Common Types

export type Severity = 'critical' | 'high' | 'medium' | 'low' | 'info';
export type Status = 'active' | 'inactive' | 'pending' | 'resolved' | 'open' | 'closed' | 'in_progress';
export type TrendDirection = 'up' | 'down' | 'stable';

export interface User {
  id: string;
  name: string;
  email: string;
  role: UserRole;
  avatar?: string;
  department?: string;
  lastLogin?: string;
  status: 'active' | 'inactive' | 'locked';
  mfaEnabled: boolean;
  createdAt: string;
  updatedAt: string;
}

export type UserRole =
  | 'super_admin'
  | 'admin'
  | 'security_analyst'
  | 'compliance_officer'
  | 'executive'
  | 'read_only'
  | 'soc_analyst';

export interface PaginationParams {
  page: number;
  pageSize: number;
  total: number;
}

export interface ApiResponse<T> {
  data: T;
  message?: string;
  success: boolean;
  pagination?: PaginationParams;
}

export interface ChartDataPoint {
  name: string;
  value: number;
  [key: string]: string | number;
}

export interface KPIMetric {
  id: string;
  label: string;
  value: string | number;
  previousValue?: string | number;
  trend?: TrendDirection;
  trendValue?: string;
  icon?: string;
  color?: 'primary' | 'secondary' | 'tertiary' | 'error' | 'success' | 'warning' | 'info' | 'default';
  description?: string;
}

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  type: 'info' | 'warning' | 'error' | 'success';
  timestamp: string;
  read: boolean;
  link?: string;
}

export interface BreadcrumbItem {
  label: string;
  href?: string;
}

export interface TableColumn<T = Record<string, unknown>> {
  key: keyof T | string;
  label: string;
  sortable?: boolean;
  width?: string;
  render?: (value: unknown, row: T) => React.ReactNode;
}

export interface FilterOption {
  label: string;
  value: string;
  count?: number;
}

export interface SelectOption {
  label: string;
  value: string;
}

export interface TimelineEvent {
  id: string;
  timestamp: string;
  title: string;
  description?: string;
  type: 'info' | 'warning' | 'error' | 'success' | 'system';
  user?: string;
}

export interface AIInsight {
  id: string;
  type: 'recommendation' | 'alert' | 'analysis' | 'prediction';
  title: string;
  description: string;
  confidence?: number;
  priority?: Severity;
  timestamp: string;
  actions?: { label: string; action: string }[];
}

export interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: string;
  thinking?: boolean;
}
