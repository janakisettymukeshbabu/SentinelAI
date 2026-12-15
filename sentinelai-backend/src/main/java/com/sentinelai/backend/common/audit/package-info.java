/**
 * {@code BaseEntity} (the audit-stamped base class every persisted document
 * extends) and the {@code AuditorAware} implementation that populates
 * created/modified-by fields.
 *
 * <p>Note: this is the base-entity audit metadata (who/when created or
 * modified a record). The separate audit *trail* - the queryable log of
 * actions in the {@code audit_logs} collection - is built in the Audit &amp;
 * Governance module, using the {@code @Auditable} annotation declared in
 * {@code common.annotation}.</p>
 */
package com.sentinelai.backend.common.audit;
