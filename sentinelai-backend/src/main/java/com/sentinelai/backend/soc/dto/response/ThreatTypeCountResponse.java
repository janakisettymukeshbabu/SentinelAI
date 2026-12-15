package com.sentinelai.backend.soc.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One row for {@code GET /api/v1/soc/top-threat-types}, matching the
 * frontend's "Detection Rules" bar-chart shape ({@code { name, value }} -
 * see {@code src/pages/soc/SOCDashboardPage.tsx}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ThreatTypeCount")
public class ThreatTypeCountResponse {

    private String name;
    private long value;
}
