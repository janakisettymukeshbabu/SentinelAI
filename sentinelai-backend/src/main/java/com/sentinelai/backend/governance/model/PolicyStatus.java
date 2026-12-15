package com.sentinelai.backend.governance.model;

/**
 * Mirrors the frontend's {@code PolicyManagementPage.tsx} {@code PolicyRow.status}
 * values ({@code 'active' | 'review' | 'draft'}) plus {@code 'archived'} for
 * a complete real lifecycle (a policy that is retired/superseded, not simply
 * deleted from the register).
 */
public enum PolicyStatus {

    DRAFT("draft"),
    REVIEW("review"),
    ACTIVE("active"),
    ARCHIVED("archived");

    private final String value;

    PolicyStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static PolicyStatus fromValue(String value) {
        for (PolicyStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown policy status: " + value);
    }
}
