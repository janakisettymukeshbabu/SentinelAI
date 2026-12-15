export type ComplianceFramework = 'ISO27001' | 'SOC2' | 'NIST' | 'GDPR' | 'PCI_DSS' | 'HIPAA' | 'CIS' | 'CMMC';
export type ComplianceStatus = 'compliant' | 'non_compliant' | 'partial' | 'not_assessed' | 'in_progress';
export type ControlStatus = 'implemented' | 'not_implemented' | 'partial' | 'not_applicable';
export type EvidenceStatus = 'approved' | 'pending_review' | 'rejected' | 'expired';

export interface ComplianceControl {
  id: string;
  assessmentId?: string;
  controlId: string;
  title: string;
  linkedPolicyId?: string;
  linkedPolicyTitle?: string;
  description: string;
  framework: ComplianceFramework;
  category: string;
  status: ControlStatus;
  owner?: string;
  evidence: ComplianceEvidence[];
  gaps: string[];
  remediationPlan?: string;
  lastAssessed?: string;
  nextReview?: string;
  weight: number;
  score?: number;
}

export interface ComplianceEvidence {
  id: string;
  name: string;
  type: 'document' | 'screenshot' | 'log' | 'report' | 'policy' | 'procedure';
  status: EvidenceStatus;
  uploadedBy: string;
  uploadedAt: string;
  expiresAt?: string;
  url?: string;
  notes?: string;
}

export interface ComplianceFrameworkSummary {
  framework: ComplianceFramework;
  displayName: string;
  status: ComplianceStatus;
  score: number;
  totalControls: number;
  implementedControls: number;
  partialControls: number;
  gapControls: number;
  lastAssessed?: string;
  nextAudit?: string;
  icon?: string;
}

export interface ComplianceGap {
  id: string;
  assessmentId?: string;
  controlId: string;
  title: string;
  framework: ComplianceFramework;
  severity: 'critical' | 'high' | 'medium' | 'low';
  description: string;
  remediation: string;
  owner?: string;
  assigneeId?: string;
  remediationTaskId?: string;
  linkedRiskId?: string;
  policyId?: string;
  dueDate?: string;
  status: 'open' | 'in_progress' | 'resolved';
}

export interface ComplianceStats {
  overallScore: number;
  compliantControls: number;
  totalControls: number;
  frameworks: number;
  criticalGaps: number;
  evidencePending: number;
  nextAudit?: string;
}

export interface ComplianceAssessment {
  id: string;
  name: string;
  framework: ComplianceFramework;
  frameworkDisplayName?: string;
  description?: string;
  leadAssessor?: string;
  leadAssessorUserId?: string;
  evaluatedControlCount?: number;
  passedControlCount?: number;
  failedControlCount?: number;
  identifiedGapCount?: number;
  complianceScore?: number;
  status: ComplianceStatus;
  targetDate?: string;
  completedAt?: string;
  createdAt?: string;
  updatedAt?: string;
}

