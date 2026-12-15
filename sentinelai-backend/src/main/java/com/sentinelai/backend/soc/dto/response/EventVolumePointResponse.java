package com.sentinelai.backend.soc.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One hourly bucket for {@code GET /api/v1/soc/event-volume}, matching the
 * shape of the frontend's area-chart data
 * ({@code { name, events, anomalies, blocked }} - see
 * {@code src/pages/soc/SOCDashboardPage.tsx}). {@code anomalies} is defined
 * as events with severity CRITICAL or HIGH - a documented, real
 * classification over persisted data, not a fabricated count.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "EventVolumePoint")
public class EventVolumePointResponse {

    /** Hour label, e.g. {@code "14:00"}. */
    private String name;

    private long events;
    private long anomalies;
    private long blocked;
}
