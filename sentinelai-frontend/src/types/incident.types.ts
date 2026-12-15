import { Severity, User, TimelineEvent } from './common.types';

export type IncidentStatus = 'open' | 'in_progress' | 'resolved' | 'closed' | 'pending';
export type IncidentCategory =
  | 'malware'
  | 'phishing'
  | 'data_breach'
  | 'unauthorized_access'
  | 'ddos'
  | 'insider_threat'
  | 'ransomware'
  | 'vulnerability_exploit'
  | 'social_engineering'
  | 'other';

export interface Incident {
  id: string;
  title: string;
  description: string;
  severity: Severity;
  status: IncidentStatus;
  category: IncidentCategory;
  assignee?: User;
  reporter: User;
  affectedAssets: string[];
  affectedSystems: string[];
  tags: string[];
  createdAt: string;
  updatedAt: string;
  resolvedAt?: string;
  closedAt?: string;
  dueDate?: string;
  timeline: TimelineEvent[];
  evidence: IncidentEvidence[];
  notes: IncidentNote[];
  metrics: IncidentMetrics;
  iocIndicators?: string[];
  mitreTechniques?: string[];
}

export interface IncidentEvidence {
  id: string;
  name: string;
  type: 'log' | 'screenshot' | 'pcap' | 'memory_dump' | 'document' | 'other';
  size: number;
  uploadedBy: string;
  uploadedAt: string;
  hash?: string;
  url?: string;
}

export interface IncidentNote {
  id: string;
  content: string;
  author: User;
  createdAt: string;
  isInternal: boolean;
}

export interface IncidentMetrics {
  mttr?: number;
  mttd?: number;
  mtta?: number;
  responseTime?: number;
  containmentTime?: number;
}

export interface IncidentStats {
  total: number;
  open: number;
  inProgress: number;
  resolved: number;
  critical: number;
  high: number;
  medium: number;
  low: number;
  avgResolutionTime: number;
  mttr: number;
}
