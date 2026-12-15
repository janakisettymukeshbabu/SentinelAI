package com.sentinelai.backend.risk.model;

/**
 * Mirrors the frontend's {@code RiskLevel} union exactly (see
 * {@code src/types/risk.types.ts}):
 * {@code 'critical' | 'high' | 'medium' | 'low' | 'negligible'}.
 */
public enum RiskLevel {

    CRITICAL("critical"),
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low"),
    NEGLIGIBLE("negligible");

    private final String value;

    RiskLevel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RiskLevel fromValue(String value) {
        for (RiskLevel level : values()) {
            if (level.value.equalsIgnoreCase(value)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown risk level: " + value);
    }
}
