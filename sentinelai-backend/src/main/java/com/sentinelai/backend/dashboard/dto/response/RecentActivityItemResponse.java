package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code dashboardService.getRecentActivity()} item
 * shape exactly (see {@code src/services/dashboard.service.ts}):
 * {@code { timestamp: string; event: string; type: string }}.
 *
 * <p>Built from real, recent records across the Incident, Vulnerability,
 * Risk, Asset, and User modules - merged and sorted by timestamp, not
 * fabricated - see {@code DashboardServiceImpl.getRecentActivity}.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RecentActivityItem")
public class RecentActivityItemResponse {

    private String timestamp;
    private String event;
    private String type;
}
