package com.sentinelai.backend.governance.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * The persisted governance policy record. Mirrors the frontend's
 * {@code PolicyManagementPage.tsx} {@code PolicyRow} (see that file - there
 * is no dedicated {@code governance.types.ts}).
 *
 * <p>{@code category} is a plain free-text field (the mock shows
 * "Security"/"HR"/"Data"/"Operations"/"Procurement"), matching the same
 * plain-string-category convention already established by
 * {@code Asset.category}/{@code Vulnerability.category}.</p>
 */
@Document(collection = "policies")
@Getter
@Setter
public class Policy extends BaseEntity {

    private String title;

    private String category;

    /** Free-form document version label, e.g. {@code "v3.2"} - not auto-incremented; the caller sets it explicitly on update. */
    private String documentVersion;

    @Indexed
    private PolicyStatus status = PolicyStatus.DRAFT;

    /** Plain passthrough string per this module's own convention (no user lookup performed). */
    private String owner;

    private String ownerUserId;

    private String reviewerUserId;

    private java.util.List<String> linkedControlIds = new java.util.ArrayList<>();

    private java.util.List<com.sentinelai.backend.compliance.model.ComplianceFramework> linkedFrameworks = new java.util.ArrayList<>();

    private String description;

    /** The policy document body/text. */
    private String content;

    private Instant lastReviewed;

    @Indexed
    private Instant nextReview;
}
