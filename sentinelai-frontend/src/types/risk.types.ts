export type RiskLevel = 'critical' | 'high' | 'medium' | 'low' | 'negligible';
export type RiskStatus = 'identified' | 'assessed' | 'treating' | 'accepted' | 'closed';
export type RiskCategory = 'technical' | 'operational' | 'compliance' | 'strategic' | 'financial' | 'reputational';

export interface Risk {
  id: string;
  title: string;
  description: string;
  category: RiskCategory;
  status: RiskStatus;
  level: RiskLevel;
  likelihood: 1 | 2 | 3 | 4 | 5;
  impact: 1 | 2 | 3 | 4 | 5;
  riskScore: number;
  residualRisk?: number;
  owner?: string;
  department?: string;
  tags: string[];
  affectedAssets: string[];
  treatments: RiskTreatment[];
  identifiedAt: string;
  reviewDate?: string;
  updatedAt: string;
  aiPrediction?: RiskPrediction;
}

export interface RiskTreatment {
  id: string;
  type: 'mitigate' | 'transfer' | 'accept' | 'avoid';
  description: string;
  status: 'planned' | 'in_progress' | 'completed';
  owner?: string;
  targetDate?: string;
  cost?: number;
  effectiveness?: number;
}

export interface RiskPrediction {
  predictedLevel: RiskLevel;
  confidence: number;
  timeframe: string;
  factors: string[];
}

export interface RiskMatrixCell {
  likelihood: number;
  impact: number;
  count: number;
  level: RiskLevel;
  risks: string[];
}

export interface RiskStats {
  total: number;
  critical: number;
  high: number;
  medium: number;
  low: number;
  treated: number;
  accepted: number;
  avgRiskScore: number;
}
