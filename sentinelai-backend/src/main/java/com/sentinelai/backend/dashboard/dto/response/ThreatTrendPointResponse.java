package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Monthly trend data point for {@code GET /api/v1/dashboard/threat-trend}.
 *
 * <p>Adapted from the frontend's generic {@code ChartDataPoint} (see
 * {@code src/types/common.types.ts}) - the mock's {@code threats}/
 * {@code blocked} fields are not reproduced here since nothing in this
 * project models blocked-threat events (that requires a firewall/IDS/SOC
 * data source this platform does not yet have - see the Module 8 SOC
 * roadmap item). Rather than fabricate those numbers, this endpoint returns
 * only what is genuinely backed by persisted data: incidents reported and
 * vulnerabilities discovered, per month, from the Incident and
 * Vulnerability modules.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ThreatTrendPoint")
public class ThreatTrendPointResponse {

    /** Month label, e.g. {@code "Jan 2026"}. */
    private String name;

    private long incidents;

    private long vulnerabilitiesDiscovered;
}
