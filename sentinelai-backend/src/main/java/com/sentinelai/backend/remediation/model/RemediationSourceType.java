package com.sentinelai.backend.remediation.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Supported source types for a RemediationTask.
 * Note: INCIDENT is intentionally excluded in Phase 2.1 as Incidents have their own working workflow.
 */
public enum RemediationSourceType {

    VULNERABILITY("vulnerability"),
    RISK("risk"),
    COMPLIANCE_GAP("compliance_gap");

    private final String value;

    RemediationSourceType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static RemediationSourceType fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Source type must not be null or blank");
        }
        for (RemediationSourceType type : values()) {
            if (type.value.equalsIgnoreCase(value) || type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported remediation source type: " + value + ". Allowed: VULNERABILITY, RISK, COMPLIANCE_GAP");
    }
}
