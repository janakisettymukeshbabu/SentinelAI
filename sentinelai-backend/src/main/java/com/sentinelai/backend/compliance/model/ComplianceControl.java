package com.sentinelai.backend.compliance.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The persisted compliance control record. Mirrors the frontend's
 * {@code ComplianceControl} (see {@code src/types/compliance.types.ts}).
 *
 * <p>Unlike Asset/Incident/Vulnerability/Risk, this entity does not reuse
 * {@code BaseEntity.createdAt} for any frontend-facing timestamp field -
 * {@code lastAssessed}/{@code nextReview} are independent, explicitly-managed
 * dates with their own business meaning (when the control was last audited,
 * not when the record was created).</p>
 *
 * <p>{@code score} defaults from {@code status} when not explicitly supplied
 * (100 implemented, 50 partial, 0 not_implemented, excluded from scoring
 * entirely when not_applicable) - see {@code ComplianceControlServiceImpl}.
 * {@code ComplianceFrameworkSummary} (a computed, non-persisted view) derives
 * its own score as the {@code weight}-weighted average of every control's
 * {@code score} within that framework.</p>
 */
@Document(collection = "compliance_controls")
@CompoundIndexes({
        @CompoundIndex(name = "framework_status_idx", def = "{'framework': 1, 'status': 1}")
})
@Getter
@Setter
public class ComplianceControl extends BaseEntity {

    @Indexed
    private String assessmentId;

    private String controlId;

    private String title;

    private String linkedPolicyId;

    private String linkedPolicyTitle;

    private String description;

    @Indexed
    private ComplianceFramework framework;

    private String category;

    @Indexed
    private ControlStatus status = ControlStatus.NOT_IMPLEMENTED;

    private String owner;

    private List<ComplianceEvidence> evidence = new ArrayList<>();

    private List<String> gaps = new ArrayList<>();

    private String remediationPlan;

    private Instant lastAssessed;

    private Instant nextReview;

    private double weight;

    private Double score;
}
