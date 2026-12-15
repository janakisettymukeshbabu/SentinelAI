package com.sentinelai.backend.risk.model;

/**
 * Mirrors the frontend's {@code RiskStatus} union exactly (see
 * {@code src/types/risk.types.ts}):
 * {@code 'identified' | 'assessed' | 'treating' | 'accepted' | 'closed'}.
 */
public enum RiskStatus {

    IDENTIFIED("identified"),
    ASSESSED("assessed"),
    TREATING("treating"),
    ACCEPTED("accepted"),
    CLOSED("closed");

    private final String value;

    RiskStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RiskStatus fromValue(String value) {
        for (RiskStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown risk status: " + value);
    }
}
