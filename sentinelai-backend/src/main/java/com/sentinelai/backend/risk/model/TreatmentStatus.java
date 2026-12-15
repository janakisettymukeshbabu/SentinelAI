package com.sentinelai.backend.risk.model;

/**
 * Mirrors the frontend's {@code RiskTreatment.status} union (see
 * {@code src/types/risk.types.ts}): {@code 'planned' | 'in_progress' | 'completed'}.
 */
public enum TreatmentStatus {

    PLANNED("planned"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed");

    private final String value;

    TreatmentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static TreatmentStatus fromValue(String value) {
        for (TreatmentStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown treatment status: " + value);
    }
}
