export interface SocStatistics {
  eventsPerMinute: number;
  threatsBlocked24h: number;
  activeAlerts: number;
  investigating: number;
  mttrMinutes: number;
  slaCompliancePct: number;
}

export interface EventVolumePoint {
  name: string;
  events: number;
  anomalies: number;
  blocked: number;
}

export interface ThreatTypeCount {
  name: string;
  value: number;
}

export interface SecurityEvent {
  id: string;
  sourceIp: string;
  threatType: string;
  target: string;
  severity: string;
  status: string;
  description?: string;
  detectedAt?: string;
}

export interface SocActivityItem {
  id: string;
  source: string; // 'INCIDENT' | 'VULNERABILITY' | 'RISK' | 'REMEDIATION_TASK' | 'COMPLIANCE_GAP' | 'SECURITY_EVENT'
  title: string;
  description?: string;
  severity: string;
  status: string;
  timestamp?: string;
  assignee?: string;
}

export interface UnifiedSocOverview {
  activeIncidents: number;
  criticalIncidents: number;
  criticalVulnerabilities: number;
  highRiskItems: number;
  openRemediationTasks: number;
  overdueRemediationTasks: number;
  openComplianceGaps: number;
  eventsPerMinute: number;
  threatsBlocked24h: number;
  mttrMinutes: number;
  slaCompliancePct: number;
  recentActivity: SocActivityItem[];
}

