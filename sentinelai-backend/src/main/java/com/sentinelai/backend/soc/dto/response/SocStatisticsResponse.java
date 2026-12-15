package com.sentinelai.backend.soc.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Real-computed analogs of the KPI tiles on the frontend's SOC Dashboard
 * (see {@code src/pages/soc/SOCDashboardPage.tsx}). That page's numbers are
 * randomly-incrementing demo data with no backing API; this endpoint returns
 * genuine aggregates over persisted {@code SecurityEvent} records instead -
 * see {@code SecurityEventServiceImpl.getStats()} for the exact definitions.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SocStatistics")
public class SocStatisticsResponse {

    /** Events detected in the last hour, divided by 60. */
    private double eventsPerMinute;

    /** Events with status BLOCKED, detected in the last 24 hours. */
    private long threatsBlocked24h;

    /** Events not yet in a terminal state (new/monitoring/investigating). */
    private long activeAlerts;

    /** Events specifically in INVESTIGATING status. */
    private long investigating;

    /** Average minutes between detection and resolution across terminal-state events. */
    private double mttrMinutes;

    /** Percentage of terminal-state events resolved within their severity's SLA target. */
    private double slaCompliancePct;
}
