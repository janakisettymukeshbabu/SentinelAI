package com.sentinelai.backend.compliance.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Tracks the one piece of per-framework data that genuinely can't be derived
 * from {@link ComplianceControl} documents: the scheduled next-audit date.
 * Everything else in {@code ComplianceFrameworkSummary} (score, control
 * counts, status, lastAssessed) is computed live from controls - see
 * {@code ComplianceFrameworkServiceImpl}. Display name/icon are static
 * presentation constants (see {@code FrameworkDisplay}), not stored data.
 *
 * <p>Deliberately does not extend {@code BaseEntity}: this is a single
 * settable field per framework, not an audited business record. {@code id}
 * is always the framework's {@code name()}, so a save is effectively an
 * upsert keyed by framework.</p>
 */
@Document(collection = "compliance_framework_audits")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceFrameworkAudit {

    @Id
    private String id;

    private ComplianceFramework framework;

    private Instant nextAudit;

    private Instant updatedAt;
}
