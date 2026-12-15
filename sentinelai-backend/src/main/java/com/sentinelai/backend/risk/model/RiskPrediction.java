package com.sentinelai.backend.risk.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code RiskPrediction} exactly (see {@code src/types/risk.types.ts}).
 * Stored inline as {@code Risk.aiPrediction}.
 *
 * <p>Per this project's constraint of no AI/LLM integration, this is a
 * plain, client-settable data structure - nothing in this module computes a
 * prediction. It exists purely for response-contract fidelity, exactly like
 * {@code Vulnerability.aiPriorityScore}/{@code Incident.priority}: optional
 * data the client (or a future AI module) may populate, never fabricated here.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskPrediction {

    private RiskLevel predictedLevel;
    private double confidence;
    private String timeframe;
    private List<String> factors;
}
