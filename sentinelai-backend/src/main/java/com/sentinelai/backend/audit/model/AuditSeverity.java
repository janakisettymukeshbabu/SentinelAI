package com.sentinelai.backend.audit.model;

/**
 * Mirrors the frontend's {@code AuditLogsPage.tsx} {@code LogRow.severity}
 * values exactly: {@code 'low' | 'medium' | 'high'}. Assigned automatically
 * by {@code AuditLoggingAspect} based on the action/result - see its Javadoc
 * for the exact classification rule.
 */
public enum AuditSeverity {

    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");

    private final String value;

    AuditSeverity(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AuditSeverity fromValue(String value) {
        for (AuditSeverity severity : values()) {
            if (severity.value.equalsIgnoreCase(value)) {
                return severity;
            }
        }
        throw new IllegalArgumentException("Unknown audit severity: " + value);
    }
}
