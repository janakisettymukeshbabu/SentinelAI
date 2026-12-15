package com.sentinelai.backend.risk.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code RiskTreatment} exactly (see {@code src/types/risk.types.ts}).
 * Stored inline within {@code Risk.treatments}. {@code owner} is a plain
 * passthrough string per the frontend contract (declared as
 * {@code owner?: string}), same convention as
 * {@code VulnerabilityRemediation.assignedTo} - no user lookup performed.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskTreatment {

    private String id;
    private TreatmentType type;
    private String description;
    private TreatmentStatus status;
    private String owner;
    private Instant targetDate;
    private Double cost;
    private Double effectiveness;
}
