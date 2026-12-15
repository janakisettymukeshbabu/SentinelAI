export type UserRole =
  | 'super_admin'
  | 'admin'
  | 'security_analyst'
  | 'compliance_officer'
  | 'executive'
  | 'read_only'
  | 'soc_analyst'
  | 'employee'
  | 'issue_solver'
  | string;

export type UserStatus = 'active' | 'locked' | 'inactive' | 'ACTIVE' | 'LOCKED' | 'INACTIVE' | string;

export interface User {
  id: string;
  email: string;
  name: string;
  role: UserRole;
  status: UserStatus;
  avatar?: string;
  department?: string;
  permissions?: string[];
  lastLogin?: string;
  mfaEnabled?: boolean;
}

export type IncidentStatus =
  | 'open'
  | 'assigned'
  | 'in_progress'
  | 'resolved'
  | 'closed'
  | 'pending'
  | string;

export type IncidentSeverity = 'critical' | 'high' | 'medium' | 'low' | 'info' | string;

export interface TimelineEvent {
  id: string;
  timestamp: string;
  title: string;
  description?: string;
  type?: string;
  user?: string;
}

export interface IncidentNote {
  id: string;
  content: string;
  author?: {
    id: string;
    name: string;
    email: string;
    role?: string;
  };
  createdAt: string;
  isInternal?: boolean;
}

export interface Incident {
  id: string;
  title: string;
  description: string;
  severity: IncidentSeverity;
  status: IncidentStatus;
  category?: string;
  priority?: string;
  reporterId?: string;
  assigneeId?: string;
  reporter?: {
    id: string;
    name: string;
    email: string;
    role?: string;
    department?: string;
  };
  assignee?: {
    id: string;
    name: string;
    email: string;
    role?: string;
    department?: string;
  };
  timeline?: TimelineEvent[];
  notes?: IncidentNote[];
  createdAt: string;
  updatedAt?: string;
  resolvedAt?: string;
  closedAt?: string;
}

export type NotificationType =
  | 'INCIDENT_CREATED'
  | 'INCIDENT_ASSIGNED'
  | 'INCIDENT_REASSIGNED'
  | 'STATUS_CHANGED'
  | 'COMMENT_ADDED'
  | 'INCIDENT_RESOLVED'
  | 'INCIDENT_CLOSED'
  | 'TASK_ASSIGNED'
  | 'TASK_STATUS_CHANGED'
  | 'TASK_RESOLVED'
  | 'TASK_VERIFIED'
  | 'TASK_CLOSED'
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

export type RemediationStatus = 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED' | 'VERIFIED' | 'CLOSED' | string;
export type RemediationSourceType = 'VULNERABILITY' | 'RISK' | 'COMPLIANCE_GAP' | string;
export type RemediationPriority = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW' | string;

export interface RemediationTimelineEvent {
  id: string;
  timestamp: string;
  title?: string;
  description?: string;
  type?: string;
  user?: string;
  actorId?: string;
  actorName?: string;
  action?: string;
  note?: string;
}

export interface RemediationUser {
  id: string;
  name: string;
  email: string;
  role?: string;
  department?: string;
}

export interface RemediationTask {
  id: string;
  taskId: string;
  sourceEntityType: RemediationSourceType;
  sourceEntityId: string;
  sourceEntityName?: string;
  primaryAssetId?: string;
  title: string;
  description?: string;
  priority: RemediationPriority;
  status: RemediationStatus;
  assigneeId: string;
  assignee?: RemediationUser;
  assignedByUserId?: string;
  assignedBy?: RemediationUser;
  verifiedByUserId?: string;
  verifiedBy?: RemediationUser;
  dueDate?: string;
  resolutionSummary?: string;
  verificationNotes?: string;
  timeline?: RemediationTimelineEvent[];
  createdAt: string;
  updatedAt?: string;
  resolvedAt?: string;
  verifiedAt?: string;
  closedAt?: string;
}

export * from './ioc.types';
