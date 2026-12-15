/**
 * Module 9 (part 1) - Audit: the real interceptor and persistence layer
 * behind Module 0's {@code @Auditable} annotation, plus a read-only query
 * API over the resulting trail.
 *
 * <p>{@code AuditLoggingAspect} (in the {@code aspect} sub-package)
 * intercepts every {@code @Auditable}-annotated method across every module
 * built so far (Auth, Asset, Incident, Vulnerability, Risk, Compliance,
 * SOC) and persists a real {@code AuditLog} entry - no changes were needed
 * to any of those already-annotated methods. The query API
 * ({@code AuditLogController}) is deliberately read-only: a real audit
 * trail must not be editable through its own API.</p>
 */
package com.sentinelai.backend.audit;
