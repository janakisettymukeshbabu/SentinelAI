export type IocType = 'URL' | 'DOMAIN' | 'IP' | 'HASH';

export type IocVerdict = 'MALICIOUS' | 'SUSPICIOUS' | 'SAFE' | 'UNKNOWN' | 'INCONCLUSIVE';

export type IocInvestigationStatus = 'PENDING' | 'SCANNING' | 'ANALYZING' | 'COMPLETED' | 'PROVIDER_ERROR' | 'AI_ERROR' | 'FAILED';

export type IocRiskLevel = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW' | 'NEGLIGIBLE' | 'critical' | 'high' | 'medium' | 'low' | 'negligible';

export interface IocNormalizedEvidence {
  iocType?: string;
  submittedUrl?: string;
  scanId?: string;
  domain?: string;
  finalUrl?: string;
  redirectCount?: number;
  ipAddress?: string;
  ipCountry?: string;
  country?: string;
  asn?: string;
  asnName?: string;
  server?: string;
  pageTitle?: string;
  tlsIssuer?: string;
  tlsInformation?: string;
  httpStatus?: number;
  maliciousScore?: number;
  screenshotAvailable?: boolean;
  scanStatus?: string;
  contactedDomains?: string[];
  contactedIps?: string[];
  providerVerdicts?: string[];
  engineVerdicts?: string[];
  communityVerdicts?: string[];
  tags?: string[];
  categories?: string[];
  detectedBrands?: string[];
}

export interface IocAiAnalysis {
  threatSummary?: string;
  aiAssessment?: string;
  aiThreatType?: string;
  aiRiskExplanation?: string;
  aiIndicators?: string[];
  phishingIndicators?: string[];
  solverRecommendations?: string[];
  aiRecommendedInvestigationActions?: string[];
  aiRecommendedContainmentActions?: string[];
  confidenceScore?: number;
  modelUsed?: string;
  fallbackApplied?: boolean;
  aiAvailable?: boolean;
  aiErrorMessage?: string;
}

export interface IocInvestigation {
  investigationId: string;
  incidentId: string;
  submittedByUserId?: string;
  investigatorUserId?: string;
  iocType: IocType;
  iocValue: string;
  normalizedIocValue?: string;
  provider?: string;
  providerScanId?: string;
  status: IocInvestigationStatus;
  verdict: IocVerdict;
  riskLevel: IocRiskLevel;
  riskScore: number;
  riskFactors: string[];
  urlscanUuid?: string;
  urlscanReportUrl?: string;
  urlscanScreenshotUrl?: string;
  normalizedEvidence?: IocNormalizedEvidence;
  aiAnalysis?: IocAiAnalysis;
  solverNotes?: string;
  errorMessage?: string;
  createdAt?: string;
  updatedAt?: string;
  submittedAt?: string;
  completedAt?: string;
}

export interface CreateIocInvestigationPayload {
  incidentId: string;
  iocValue: string;
  value?: string;
  iocType?: IocType;
  solverNotes?: string;
  visibility?: string;
}
