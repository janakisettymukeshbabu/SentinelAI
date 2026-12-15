package com.sentinelai.backend.compliance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code ComplianceStats} exactly (see
 * {@code src/types/compliance.types.ts}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ComplianceStatistics")
public class ComplianceStatisticsResponse {

    private double overallScore;
    private long compliantControls;
    private long totalControls;
    private long frameworks;
    private long criticalGaps;
    private long evidencePending;
    private String nextAudit;
}
