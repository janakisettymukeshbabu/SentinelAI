package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One severity bucket for {@code GET /api/v1/dashboard/severity-distribution}.
 * {@code value} is the combined count of non-deleted incidents and
 * vulnerabilities at that severity - a real cross-module aggregation, not
 * per-source-broken-out data (matching the frontend mock's single combined
 * total per bucket).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SeverityDistributionPoint")
public class SeverityDistributionPointResponse {

    private String name;
    private long value;
    private String color;
}
