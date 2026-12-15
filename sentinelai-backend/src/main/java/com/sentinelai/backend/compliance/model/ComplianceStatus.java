package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ComplianceStatus} union exactly (see
 * {@code src/types/compliance.types.ts}): {@code 'compliant' | 'non_compliant' |
 * 'partial' | 'not_assessed' | 'in_progress'}. Backs the computed
 * per-framework rollup ({@code ComplianceFrameworkSummary.status}).
 */
public enum ComplianceStatus {

    COMPLIANT("compliant"),
    NON_COMPLIANT("non_compliant"),
    PARTIAL("partial"),
    NOT_ASSESSED("not_assessed"),
    IN_PROGRESS("in_progress");

    private final String value;

    ComplianceStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ComplianceStatus fromValue(String value) {
        for (ComplianceStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown compliance status: " + value);
    }
}
