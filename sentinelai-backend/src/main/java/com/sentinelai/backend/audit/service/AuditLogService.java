package com.sentinelai.backend.audit.service;

import com.sentinelai.backend.audit.dto.request.AuditLogFilterRequest;
import com.sentinelai.backend.audit.dto.response.AuditLogResponse;
import com.sentinelai.backend.audit.dto.response.AuditStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Read-only by design - audit trail entries are written exclusively by
 * {@code AuditLoggingAspect}. There is no create/update/delete here; a real
 * audit trail must not be editable through its own API.
 */
public interface AuditLogService {

    AuditLogResponse getById(String id);

    Page<AuditLogResponse> search(AuditLogFilterRequest filter, Pageable pageable);

    AuditStatisticsResponse getStats();
}
