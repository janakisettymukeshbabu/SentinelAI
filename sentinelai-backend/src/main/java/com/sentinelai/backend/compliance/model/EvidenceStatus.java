package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code EvidenceStatus} union exactly (see
 * {@code src/types/compliance.types.ts}):
 * {@code 'approved' | 'pending_review' | 'rejected' | 'expired'}.
 */
public enum EvidenceStatus {

    APPROVED("approved"),
    PENDING_REVIEW("pending_review"),
    REJECTED("rejected"),
    EXPIRED("expired");

    private final String value;

    EvidenceStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static EvidenceStatus fromValue(String value) {
        for (EvidenceStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown evidence status: " + value);
    }
}
