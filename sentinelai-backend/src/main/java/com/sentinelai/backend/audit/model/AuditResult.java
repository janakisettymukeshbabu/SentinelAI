package com.sentinelai.backend.audit.model;

/**
 * Mirrors the frontend's {@code AuditLogsPage.tsx} {@code LogRow.result}
 * values exactly: {@code 'success' | 'failure'}.
 */
public enum AuditResult {

    SUCCESS("success"),
    FAILURE("failure");

    private final String value;

    AuditResult(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AuditResult fromValue(String value) {
        for (AuditResult result : values()) {
            if (result.value.equalsIgnoreCase(value)) {
                return result;
            }
        }
        throw new IllegalArgumentException("Unknown audit result: " + value);
    }
}
