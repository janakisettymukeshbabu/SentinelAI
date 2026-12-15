package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "IncidentMetrics")
public class IncidentMetricsDto {

    private Double mttr;
    private Double mttd;
    private Double mtta;
    private Double responseTime;
    private Double containmentTime;
}
