package com.sentinelai.backend.audit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code LogRow} exactly (see
 * {@code src/pages/audit/AuditLogsPage.tsx}):
 * {@code { id, timestamp, user, action, resource, ip, result, severity }}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AuditLog")
public class AuditLogResponse {

    private String id;
    private String timestamp;
    private String user;
    private String action;
    private String resource;
    private String ip;
    private String result;
    private String severity;
    private String entityType;
    private String entityId;
    private String details;
}
