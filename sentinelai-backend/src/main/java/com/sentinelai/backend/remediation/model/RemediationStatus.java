package com.sentinelai.backend.remediation.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Strict lifecycle states for a RemediationTask:
 * ASSIGNED -> IN_PROGRESS -> RESOLVED -> VERIFIED -> CLOSED (terminal)
 */
public enum RemediationStatus {

    ASSIGNED("assigned"),
    IN_PROGRESS("in_progress"),
    RESOLVED("resolved"),
    VERIFIED("verified"),
    CLOSED("closed");

    private final String value;

    RemediationStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public boolean isTerminal() {
        return this == CLOSED;
    }

    @JsonCreator
    public static RemediationStatus fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Remediation status must not be null or blank");
        }
        for (RemediationStatus status : values()) {
            if (status.value.equalsIgnoreCase(value) || status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown remediation status: " + value);
    }
}
