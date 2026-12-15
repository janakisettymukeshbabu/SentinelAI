/**
 * {@code AuditLoggingAspect} - the single {@code @Aspect} that makes every
 * {@code @Auditable}-annotated method across every module actually produce
 * an audit trail entry. See its Javadoc for the full interception and
 * entity-id-extraction strategy.
 */
package com.sentinelai.backend.audit.aspect;
