package com.sentinelai.backend.reporting.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One slice of the "Risk Distribution" donut chart on
 * {@code ExecutiveReportsPage.tsx} - computed live from Module 5's
 * {@code RiskRepository}, grouped by category, not tied to any specific
 * generated report.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RiskDistributionSlice")
public class RiskDistributionSliceResponse {

    private String name;
    private long value;
    private String color;
}
