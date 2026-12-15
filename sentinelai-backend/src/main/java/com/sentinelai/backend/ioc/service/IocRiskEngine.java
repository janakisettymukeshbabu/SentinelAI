package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;

/**
 * Deterministic IOC Risk Engine.
 * Evaluates raw and normalized scan evidence alongside URL heuristics to produce
 * a deterministic security verdict, risk score (0-100), and risk factors.
 *
 * <p><strong>CRITICAL SECURITY INVARIANT:</strong> AI models must NEVER override
 * the output of this deterministic security verdict.</p>
 */
public interface IocRiskEngine {

    /**
     * Evaluates security evidence and produces a bounded 0-100 risk score,
     * mapped RiskLevel, IocVerdict, and explanation risk factors.
     *
     * @param evidence normalized evidence from urlscan or threat intelligence
     * @param iocValue suspicious target string (e.g. URL)
     * @return deterministic risk assessment
     */
    IocRiskAssessment evaluate(IocNormalizedEvidence evidence, String iocValue);
}
