package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code AssetRiskLevel} union (see {@code src/types/asset.types.ts}):
 * {@code 'critical' | 'high' | 'medium' | 'low'}. Backs {@code Asset.criticality}.
 */
public enum AssetRiskLevel {

    CRITICAL("critical"),
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low");

    private final String value;

    AssetRiskLevel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AssetRiskLevel fromValue(String value) {
        for (AssetRiskLevel level : values()) {
            if (level.value.equalsIgnoreCase(value)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown asset risk level: " + value);
    }
}
