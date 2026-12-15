package com.sentinelai.backend.asset.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * Mirrors the frontend's {@code AssetStats} exactly (see {@code src/types/asset.types.ts}):
 * <pre>
 * interface AssetStats {
 *   total: number; active: number; atRisk: number; critical: number;
 *   withVulnerabilities: number; discovered24h: number; byType: Record&lt;AssetType, number&gt;;
 * }
 * </pre>
 * {@code byType} always includes every {@code AssetType} key (zero-filled if
 * an asset type currently has no records), matching the frontend mock's shape.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AssetStats")
public class AssetStatsDto {

    private long total;
    private long active;
    private long atRisk;
    private long critical;
    private long withVulnerabilities;
    private long discovered24h;
    private Map<String, Long> byType;
}
