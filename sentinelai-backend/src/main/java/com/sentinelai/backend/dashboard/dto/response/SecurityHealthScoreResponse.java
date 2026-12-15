package com.sentinelai.backend.dashboard.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code dashboardService.getSecurityHealthScore()}
 * return shape exactly (see {@code src/services/dashboard.service.ts}):
 * {@code { overall: number; categories: { name, score, max }[] }}.
 *
 * <p>The category <em>names</em> deliberately differ from the frontend
 * mock's ("Identity &amp; Access", "Cloud Security", "Threat Intelligence", etc.) -
 * this platform has no real data source for those yet (no IAM/cloud-posture/
 * threat-intel integration exists). Instead, each category here is computed
 * from a module this project actually has: Asset, Incident, Vulnerability,
 * Compliance, and Risk - see {@code DashboardServiceImpl.getHealthScore}.
 * The response <em>shape</em> is fully contract-compliant either way, since
 * category names were never a fixed enum on the frontend type.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SecurityHealthScore")
public class SecurityHealthScoreResponse {

    private double overall;
    private List<HealthCategoryResponse> categories;
}
