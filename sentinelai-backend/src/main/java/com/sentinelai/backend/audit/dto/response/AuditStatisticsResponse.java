package com.sentinelai.backend.audit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code AuditLogsPage.tsx} KPI tiles
 * ({@code totalEvents24h}, {@code activeUsers}, {@code authFailures},
 * {@code suspicious}) - all real-computed from persisted {@link
 * com.sentinelai.backend.audit.model.AuditLog} entries over the last 24
 * hours; see {@code AuditLogServiceImpl.getStats()} for exact definitions.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AuditStatistics")
public class AuditStatisticsResponse {

    private long totalEvents24h;
    private long activeUsers;
    private long authFailures;
    private long suspicious;
}
