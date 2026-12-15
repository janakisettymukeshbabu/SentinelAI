package com.sentinelai.backend.incident.model;

/**
 * Mirrors the frontend's {@code IncidentStatus} union exactly (see
 * {@code src/types/incident.types.ts}):
 * {@code 'open' | 'in_progress' | 'resolved' | 'closed' | 'pending'}.
 */
public enum IncidentStatus {

    OPEN("open"),
    ASSIGNED("assigned"),
    IN_PROGRESS("in_progress"),
    RESOLVED("resolved"),
    CLOSED("closed"),
    PENDING("pending");

    private final String value;

    IncidentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static IncidentStatus fromValue(String value) {
        for (IncidentStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown incident status: " + value);
    }
}
