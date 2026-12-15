package com.sentinelai.backend.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a service method whose invocation should be recorded to the audit
 * trail (the {@code audit_logs} collection).
 *
 * <p><strong>Module 0 scaffold only:</strong> this annotation has no behavior
 * yet - no aspect is registered to intercept it. It is declared now so
 * business modules (Incident, Vulnerability, Risk, Compliance, ...) can
 * annotate their write operations as they're built, and the Audit &amp;
 * Governance module can later add a single {@code @Aspect} that intercepts
 * every {@code @Auditable} call without requiring changes to any other
 * module.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Auditable {

    /**
     * Short, human-readable action name, e.g. "INCIDENT_CREATED",
     * "VULNERABILITY_STATUS_CHANGED". Free-form until the Audit module
     * defines a canonical action registry.
     */
    String action();

    /**
     * The entity type this action applies to, e.g. "Incident", "Asset".
     */
    String entityType();
}
