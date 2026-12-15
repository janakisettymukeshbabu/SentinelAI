package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;

/**
 * Deterministic Risk Assessment Service for IOCs.
 * Determines risk level (LOW, MEDIUM, HIGH, CRITICAL) and verdict based on empirical security evidence.
 */
public interface RiskAssessmentService {

    /**
     * Evaluates normalized security evidence against deterministic scoring rules.
     *
     * @param evidence normalized evidence extracted from scanning providers
     * @param iocValue the analyzed indicator value (URL or host)
     * @return deterministic risk assessment
     */
    IocRiskAssessment assessRisk(IocNormalizedEvidence evidence, String iocValue);
}
