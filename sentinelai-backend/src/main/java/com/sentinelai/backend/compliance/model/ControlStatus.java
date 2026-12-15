package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ControlStatus} union exactly (see
 * {@code src/types/compliance.types.ts}):
 * {@code 'implemented' | 'not_implemented' | 'partial' | 'not_applicable'}.
 */
public enum ControlStatus {

    IMPLEMENTED("implemented"),
    NOT_IMPLEMENTED("not_implemented"),
    PARTIAL("partial"),
    NOT_APPLICABLE("not_applicable");

    private final String value;

    ControlStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ControlStatus fromValue(String value) {
        for (ControlStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown control status: " + value);
    }
}
