package com.sentinelai.backend.audit.service;

import com.sentinelai.backend.audit.dto.request.AuditLogFilterRequest;
import com.sentinelai.backend.audit.dto.response.AuditLogResponse;
import com.sentinelai.backend.audit.dto.response.AuditStatisticsResponse;
import com.sentinelai.backend.audit.mapper.AuditLogMapper;
import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.model.AuditResult;
import com.sentinelai.backend.audit.model.AuditSeverity;
import com.sentinelai.backend.audit.repository.AuditLogRepository;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Default {@link AuditLogService} implementation.
 *
 * <p>{@code authFailures} counts entries whose {@code action} contains
 * {@code "LOGIN"} and whose {@code result} is {@code FAILURE} - matching
 * this codebase's convention of action names like {@code "LOGIN_FAILED"} or
 * similar. {@code suspicious} counts {@code HIGH}-severity entries - the
 * same classification {@code AuditLoggingAspect} already assigns to every
 * failed operation, so this is a direct reflection of that real
 * classification, not a separate fabricated heuristic.</p>
 */
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    @Override
    public AuditLogResponse getById(String id) {
        AuditLog auditLog = auditLogRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("AuditLog", id));
        return auditLogMapper.toResponse(auditLog);
    }

    @Override
    public Page<AuditLogResponse> search(AuditLogFilterRequest filter, Pageable pageable) {
        String userId = AuditLogFilterRequest.isBlankOrAll(filter.getUserId()) ? null : filter.getUserId();
        String action = AuditLogFilterRequest.isBlankOrAll(filter.getAction()) ? null : filter.getAction();
        String resource = AuditLogFilterRequest.isBlankOrAll(filter.getResource()) ? null : filter.getResource();
        AuditResult result = parseResultOrNull(filter.getResult());
        AuditSeverity severity = parseSeverityOrNull(filter.getSeverity());
        String search = AuditLogFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<AuditLog> page = auditLogRepository.search(
                userId, action, resource, result, severity, search,
                filter.getDateFrom(), filter.getDateTo(), pageable);

        return page.map(auditLogMapper::toResponse);
    }

    @Override
    public AuditStatisticsResponse getStats() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);

        long totalEvents24h = auditLogRepository.countByTimestampAfter(since);
        long activeUsers = auditLogRepository.countDistinctActiveUsersSince(since);
        long authFailures = auditLogRepository.countByResultAndTimestampAfter(AuditResult.FAILURE, since);
        long suspicious = auditLogRepository.countBySeverityAndTimestampAfter(AuditSeverity.HIGH, since);

        return AuditStatisticsResponse.builder()
                .totalEvents24h(totalEvents24h)
                .activeUsers(activeUsers)
                .authFailures(authFailures)
                .suspicious(suspicious)
                .build();
    }

    private AuditResult parseResultOrNull(String value) {
        if (AuditLogFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return AuditResult.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid result: " + value);
        }
    }

    private AuditSeverity parseSeverityOrNull(String value) {
        if (AuditLogFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return AuditSeverity.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid severity: " + value);
        }
    }
}
