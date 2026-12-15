package com.sentinelai.backend.audit.repository;

import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.model.AuditResult;
import com.sentinelai.backend.audit.model.AuditSeverity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

/**
 * Accepts typed, already-parsed filter values rather than the
 * {@code AuditLogFilterRequest} DTO directly - same convention as every
 * other module's custom repository fragment.
 */
public interface AuditLogRepositoryCustom {

    Page<AuditLog> search(String userId,
                           String action,
                           String resource,
                           AuditResult result,
                           AuditSeverity severity,
                           String searchText,
                           Instant dateFrom,
                           Instant dateTo,
                           Pageable pageable);

    /** Count of distinct {@code userId} values among entries with {@code timestamp >= since}. */
    long countDistinctActiveUsersSince(Instant since);
}
