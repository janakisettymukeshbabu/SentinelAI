package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code IncidentStats} exactly (see
 * {@code src/types/incident.types.ts}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "IncidentStatistics")
public class IncidentStatisticsResponse {

    private long total;
    private long open;
    private long inProgress;
    private long resolved;
    private long critical;
    private long high;
    private long medium;
    private long low;
    private double avgResolutionTime;
    private double mttr;
}
