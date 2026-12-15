package com.sentinelai.backend.audit.mapper;

import com.sentinelai.backend.audit.dto.response.AuditLogResponse;
import com.sentinelai.backend.audit.model.AuditLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Maps {@link AuditLog} to {@link AuditLogResponse}. Entity-to-DTO only -
 * there is no request-side mapping since this API is read-only (see
 * {@code AuditLog}'s Javadoc for why).
 */
@Mapper(componentModel = "spring")
public interface AuditLogMapper {

    @Mapping(target = "timestamp", expression = "java(auditLog.getTimestamp() == null ? null : auditLog.getTimestamp().toString())")
    @Mapping(target = "user", source = "actor")
    @Mapping(target = "ip", source = "ipAddress")
    @Mapping(target = "result", expression = "java(auditLog.getResult() == null ? null : auditLog.getResult().getValue())")
    @Mapping(target = "severity", expression = "java(auditLog.getSeverity() == null ? null : auditLog.getSeverity().getValue())")
    AuditLogResponse toResponse(AuditLog auditLog);
}
