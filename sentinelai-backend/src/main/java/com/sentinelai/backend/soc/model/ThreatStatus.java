package com.sentinelai.backend.soc.model;

/**
 * Covers the frontend SOC Dashboard's example statuses
 * ({@code 'blocked' | 'investigating' | 'monitoring'}, see
 * {@code src/pages/soc/SOCDashboardPage.tsx}) plus the remaining states a
 * real detection lifecycle needs: {@code new} (just ingested, not yet
 * triaged), {@code resolved}, and {@code false_positive}.
 */
public enum ThreatStatus {

    NEW("new"),
    MONITORING("monitoring"),
    INVESTIGATING("investigating"),
    BLOCKED("blocked"),
    RESOLVED("resolved"),
    FALSE_POSITIVE("false_positive");

    private final String value;

    ThreatStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ThreatStatus fromValue(String value) {
        for (ThreatStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown threat status: " + value);
    }

    /** Terminal states after which {@code SecurityEvent.resolvedAt} is set and MTTR is measurable. */
    public boolean isTerminal() {
        return this == BLOCKED || this == RESOLVED || this == FALSE_POSITIVE;
    }
}
