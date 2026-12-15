package com.sentinelai.backend.audit.aspect;

import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.model.AuditResult;
import com.sentinelai.backend.audit.model.AuditSeverity;
import com.sentinelai.backend.audit.repository.AuditLogRepository;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.Instant;

/**
 * Intercepts every {@code @Auditable}-annotated service method across every
 * module and persists a real {@link AuditLog} entry - this is the
 * interceptor Module 0's Javadoc on {@code @Auditable} said would arrive "in
 * the future Audit &amp; Governance module". No changes were made to any of
 * the already-annotated methods across Auth, Asset, Incident,
 * Vulnerability, Risk, Compliance, and SOC - they all start actually being
 * audited the moment this class is on the classpath.
 *
 * <p><strong>Entity id extraction</strong> relies on two conventions already
 * consistent across every module in this codebase:
 * <ul>
 *   <li>Mutating methods other than {@code create} take the target id as
 *       their first {@code String} parameter ({@code update(id, request)},
 *       {@code delete(id)}, {@code updateStatus(id, request)},
 *       {@code assign(id, request, actorId)}) - captured directly from
 *       {@code joinPoint.getArgs()}.</li>
 *   <li>{@code create} methods return a DTO with a public {@code getId()}
 *       method - captured reflectively from the return value.</li>
 * </ul>
 * If neither applies, {@code entityId} is simply left null - this never
 * fails the audit write or the underlying call.</p>
 *
 * <p><strong>Failure isolation:</strong> any exception while resolving the
 * actor, IP, or persisting the log is caught and logged at WARN, never
 * propagated - a failure to audit must never break the business operation
 * being audited.</p>
 */
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditLoggingAspect.class);

    private final AuditLogRepository auditLogRepository;
    private final UserService userService;

    @Around("@annotation(auditable)")
    public Object logAudit(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        String userId = currentUserId();
        String entityIdFromArgs = isSensitiveAuthAction(auditable.action())
                ? null
                : extractEntityIdFromArgs(joinPoint.getArgs());

        try {
            Object result = joinPoint.proceed();
            String entityId = entityIdFromArgs != null ? entityIdFromArgs : extractEntityIdFromReturn(result);
            safeguard(() -> persist(userId, auditable, entityId, AuditResult.SUCCESS, null));
            return result;
        } catch (Throwable ex) {
            safeguard(() -> persist(userId, auditable, entityIdFromArgs, AuditResult.FAILURE, sanitizeDetails(ex.getMessage())));
            throw ex;
        }
    }

    private boolean isSensitiveAuthAction(String action) {
        if (action == null) {
            return false;
        }
        String upper = action.toUpperCase();
        return upper.contains("LOGIN")
                || upper.contains("LOGOUT")
                || upper.contains("TOKEN")
                || upper.contains("PASSWORD");
    }

    private String sanitizeDetails(String details) {
        if (details == null || details.isBlank()) {
            return details;
        }
        // Strip Bearer tokens and JWT-shaped strings before writing audit records
        String sanitized = details.replaceAll("(?i)bearer\\s+[a-zA-Z0-9_\\-\\.]+", "Bearer [REDACTED]");
        return sanitized.replaceAll("eyJ[a-zA-Z0-9_\\-]+\\.[a-zA-Z0-9_\\-]+\\.[a-zA-Z0-9_\\-]+", "[REDACTED_JWT]");
    }

    private void persist(String userId, Auditable auditable, String entityId, AuditResult result, String details) {
        AuditLog auditLog = AuditLog.builder()
                .timestamp(Instant.now())
                .userId(userId)
                .actor(resolveActor(userId))
                .action(auditable.action())
                .entityType(auditable.entityType())
                .entityId(entityId)
                .resource(toResourceName(auditable.entityType()))
                .ipAddress(currentIpAddress())
                .result(result)
                .severity(classifySeverity(auditable.action(), result))
                .details(details)
                .build();

        auditLogRepository.save(auditLog);
    }

    private String currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return authentication.getName();
    }

    private String resolveActor(String userId) {
        if (userId == null) {
            return "system";
        }
        try {
            return userService.findById(userId).getEmail();
        } catch (ResourceNotFoundException ex) {
            return userId;
        }
    }

    private String currentIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return null;
            }
            HttpServletRequest request = attributes.getRequest();
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                return forwardedFor.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception ex) {
            return null;
        }
    }

    private String extractEntityIdFromArgs(Object[] args) {
        if (args != null && args.length > 0 && args[0] instanceof String stringArg) {
            return stringArg;
        }
        return null;
    }

    private String extractEntityIdFromReturn(Object result) {
        if (result == null) {
            return null;
        }
        try {
            Method getId = result.getClass().getMethod("getId");
            Object value = getId.invoke(result);
            return value instanceof String ? (String) value : null;
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    private AuditSeverity classifySeverity(String action, AuditResult result) {
        if (result == AuditResult.FAILURE) {
            return AuditSeverity.HIGH;
        }
        if (action != null && action.contains("DELETE")) {
            return AuditSeverity.MEDIUM;
        }
        return AuditSeverity.LOW;
    }

    /** Converts a PascalCase entity type (e.g. "SecurityEvent") to lower_snake_case ("security_event"). */
    private String toResourceName(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return null;
        }
        return entityType.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
    }

    @FunctionalInterface
    private interface AuditWrite {
        void run();
    }

    private void safeguard(AuditWrite write) {
        try {
            write.run();
        } catch (Exception ex) {
            log.warn("Failed to persist audit log entry: {}", ex.getMessage(), ex);
        }
    }
}
