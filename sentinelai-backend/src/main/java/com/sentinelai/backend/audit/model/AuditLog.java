package com.sentinelai.backend.audit.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * A single audit-trail entry. Written exclusively by
 * {@code AuditLoggingAspect} intercepting every {@code @Auditable}-annotated
 * service method across every module (Auth, Asset, Incident, Vulnerability,
 * Risk, Compliance, SOC) - this is the interceptor Module 0's Javadoc on
 * {@code @Auditable} said would exist "in the future Audit &amp; Governance
 * module". No other class ever constructs or persists an {@code AuditLog}.
 *
 * <p>Deliberately does <strong>not</strong> extend {@code BaseEntity}: an
 * audit trail is itself the record of who-changed-what-when, so giving it
 * its own {@code createdBy}/soft-delete semantics would be circular. It also
 * has no update/delete path - see {@code AuditLogService}, which is
 * read-only by design; a real audit trail must not be editable through its
 * own API.</p>
 *
 * <p>{@code actor} is a denormalized display string (the user's email at
 * write-time), captured alongside the nullable {@code userId} reference, so
 * historical entries stay readable even if the referenced user is later
 * renamed or deleted.</p>
 */
@Document(collection = "audit_logs")
@CompoundIndexes({
        @CompoundIndex(name = "timestamp_idx", def = "{'timestamp': -1}"),
        @CompoundIndex(name = "userId_timestamp_idx", def = "{'userId': 1, 'timestamp': -1}")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    private String id;

    @Indexed
    private Instant timestamp;

    /** Nullable - null for unauthenticated/system-originated events. */
    private String userId;

    /** Denormalized display string (email), captured at write-time. */
    private String actor;

    @Indexed
    private String action;

    private String entityType;

    private String entityId;

    /** Lower-cased {@code entityType}, matching the frontend's "resource" column concept. */
    private String resource;

    private String ipAddress;

    private AuditResult result;

    private AuditSeverity severity;

    /** Exception message on failure, or other free-text context; null on ordinary success. */
    private String details;
}
