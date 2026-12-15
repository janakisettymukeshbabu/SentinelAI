package com.sentinelai.backend.compliance.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * The persisted compliance gap record. Mirrors the frontend's
 * {@code ComplianceGap} (see {@code src/types/compliance.types.ts}).
 *
 * <p>{@code controlId} references a {@link ComplianceControl} by its
 * {@code controlId} string (e.g. {@code "A.5.1"}), the same decoupled
 * reference-by-id pattern used for Asset references throughout the platform -
 * this module never performs a live join between the two collections when
 * listing/reading gaps; {@code ComplianceControlServiceImpl} only reads
 * {@code ComplianceControl.gaps} (the plain string list) when a gap's
 * lifecycle needs reflecting there.</p>
 */
@Document(collection = "compliance_gaps")
@Getter
@Setter
public class ComplianceGap extends BaseEntity {

    @Indexed
    private String assessmentId;

    @Indexed
    private String controlId;

    private String title;

    @Indexed
    private ComplianceFramework framework;

    @Indexed
    private GapSeverity severity;

    private String description;

    private String remediation;

    private String owner;

    @Indexed
    private String assigneeId;

    @Indexed
    private String remediationTaskId;

    private String linkedRiskId;

    private String policyId;

    private Instant dueDate;

    @Indexed
    private GapStatus status = GapStatus.OPEN;
}
