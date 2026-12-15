package com.sentinelai.backend.compliance.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code ComplianceEvidence} exactly (see {@code src/types/compliance.types.ts}).
 * Stored inline within {@code ComplianceControl.evidence}. {@code uploadedBy}
 * is a plain passthrough string per the frontend contract, same convention
 * as {@code VulnerabilityRemediation.assignedTo}/{@code RiskTreatment.owner} -
 * no user lookup performed.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceEvidence {

    private String id;
    private String name;
    private EvidenceType type;
    private EvidenceStatus status;
    private String uploadedBy;
    private Instant uploadedAt;
    private Instant expiresAt;
    private String url;
    private String notes;
}
