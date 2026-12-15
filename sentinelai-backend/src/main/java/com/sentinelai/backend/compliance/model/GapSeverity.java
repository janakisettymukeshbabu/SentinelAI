package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ComplianceGap.severity} union (see
 * {@code src/types/compliance.types.ts}): {@code 'critical' | 'high' | 'medium' | 'low'}.
 */
public enum GapSeverity {

    CRITICAL("critical"),
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low");

    private final String value;

    GapSeverity(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static GapSeverity fromValue(String value) {
        for (GapSeverity severity : values()) {
            if (severity.value.equalsIgnoreCase(value)) {
                return severity;
            }
        }
        throw new IllegalArgumentException("Unknown gap severity: " + value);
    }
}
