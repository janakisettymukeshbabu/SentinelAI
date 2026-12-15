package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code Asset.complianceStatus} union (see
 * {@code src/types/asset.types.ts}): {@code 'compliant' | 'non_compliant' | 'partial' | 'unknown'}.
 *
 * <p>Local to the Asset module for now - the future Compliance module may
 * introduce its own, richer compliance model; this enum only backs the
 * lightweight per-asset summary field the frontend displays.</p>
 */
public enum ComplianceStatus {

    COMPLIANT("compliant"),
    NON_COMPLIANT("non_compliant"),
    PARTIAL("partial"),
    UNKNOWN("unknown");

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
