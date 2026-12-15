export type RemediationStatus = 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED' | 'VERIFIED' | 'CLOSED';
export type RemediationSourceType = 'VULNERABILITY' | 'RISK' | 'COMPLIANCE_GAP';
export type RemediationPriority = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW';

export interface RemediationUser {
  id: string;
  name: string;
  email: string;
  role?: string;
  department?: string;
}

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

export interface RemediationStats {
  total: number;
  assigned: number;
  inProgress: number;
  resolved: number;
  verified: number;
  closed: number;
  overdue: number;
  critical: number;
  high: number;
  medium: number;
  low: number;
  vulnerabilities: number;
  risks: number;
  complianceGaps: number;
}
