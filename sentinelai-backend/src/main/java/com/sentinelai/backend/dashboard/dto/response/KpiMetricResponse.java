package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code KPIMetric} exactly (see
 * {@code src/types/common.types.ts}):
 * <pre>
 * interface KPIMetric {
 *   id: string; label: string; value: string | number;
 *   previousValue?: string | number; trend?: TrendDirection; trendValue?: string;
 *   icon?: string; color?: '...'; description?: string;
 * }
 * </pre>
 * {@code value}/{@code previousValue} are typed as plain {@code String} here
 * (the frontend's {@code string | number} union has no single Java
 * equivalent; every KPI on this dashboard renders as a formatted string
 * anyway, e.g. {@code "94%"}, {@code "4,847"}).
 *
 * <p>{@code previousValue}/{@code trend}/{@code trendValue} are omitted
 * (left {@code null}) by every KPI this module produces: computing a true
 * historical trend would require point-in-time snapshots this project does
 * not persist. All three are optional on the frontend type, so this is
 * fully contract-compliant - no fabricated trend data is ever returned.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "KpiMetric")
public class KpiMetricResponse {

    private String id;
    private String label;
    private String value;
    private String previousValue;
    private String trend;
    private String trendValue;
    private String icon;
    private String color;
    private String description;
}
