package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ComplianceGap.status} union (see
 * {@code src/types/compliance.types.ts}): {@code 'open' | 'in_progress' | 'resolved'}.
 */
public enum GapStatus {

    OPEN("open"),
    IN_PROGRESS("in_progress"),
    RESOLVED("resolved");

    private final String value;

    GapStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static GapStatus fromValue(String value) {
        for (GapStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown gap status: " + value);
    }
}
