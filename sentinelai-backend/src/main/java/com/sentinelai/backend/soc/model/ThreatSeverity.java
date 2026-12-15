package com.sentinelai.backend.soc.model;

/**
 * Same 5-level severity concept used throughout the project (see
 * {@code IncidentSeverity}, {@code VulnerabilitySeverity}), local to this
 * module: {@code 'critical' | 'high' | 'medium' | 'low' | 'info'}.
 */
public enum ThreatSeverity {

    CRITICAL("critical"),
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low"),
    INFO("info");

    private final String value;

    ThreatSeverity(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ThreatSeverity fromValue(String value) {
        for (ThreatSeverity severity : values()) {
            if (severity.value.equalsIgnoreCase(value)) {
                return severity;
            }
        }
        throw new IllegalArgumentException("Unknown threat severity: " + value);
    }
}
