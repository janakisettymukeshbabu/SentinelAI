package com.sentinelai.backend.risk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code RiskStats} exactly (see {@code src/types/risk.types.ts}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RiskStatistics")
public class RiskStatisticsResponse {

    private long total;
    private long critical;
    private long high;
    private long medium;
    private long low;
    private long treated;
    private long accepted;
    private double avgRiskScore;
}
