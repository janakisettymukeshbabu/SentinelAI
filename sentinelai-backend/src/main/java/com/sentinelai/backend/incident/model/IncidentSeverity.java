package com.sentinelai.backend.incident.model;

/**
 * Mirrors the frontend's {@code Severity} union used by {@code Incident.severity}
 * (see {@code src/types/common.types.ts}): {@code 'critical' | 'high' | 'medium' | 'low' | 'info'}.
 */
public enum IncidentSeverity {

    CRITICAL("critical"),
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low"),
    INFO("info");

    private final String value;

    IncidentSeverity(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static IncidentSeverity fromValue(String value) {
        for (IncidentSeverity severity : values()) {
            if (severity.value.equalsIgnoreCase(value)) {
                return severity;
            }
        }
        throw new IllegalArgumentException("Unknown incident severity: " + value);
    }
}
