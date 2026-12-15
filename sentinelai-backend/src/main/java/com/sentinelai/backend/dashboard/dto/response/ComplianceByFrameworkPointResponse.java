package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One framework's row for {@code GET /api/v1/dashboard/compliance-by-framework}.
 * Adapted from the frontend's generic {@code ChartDataPoint} - directly
 * reuses Module 6's {@code ComplianceFrameworkService.getAllSummaries()}
 * (real, live-computed scores/control counts), not fabricated data.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ComplianceByFrameworkPoint")
public class ComplianceByFrameworkPointResponse {

    private String name;
    private double score;
    private int controls;
}
