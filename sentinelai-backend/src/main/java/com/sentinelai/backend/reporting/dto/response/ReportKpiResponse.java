package com.sentinelai.backend.reporting.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's shared {@code KPIMetric} (see
 * {@code src/types/common.types.ts}), kept local to this module rather than
 * reusing the Dashboard module's {@code KpiMetricResponse} - same
 * package-by-feature decoupling convention every module has followed
 * (e.g. {@code IncidentUserDto} mirrors {@code User} instead of importing
 * Auth's {@code AuthUserDto}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ReportKpi")
public class ReportKpiResponse {

    private String id;
    private String label;
    private String value;
    private String trend;
    private String trendValue;
    private String color;
    private String description;
}
