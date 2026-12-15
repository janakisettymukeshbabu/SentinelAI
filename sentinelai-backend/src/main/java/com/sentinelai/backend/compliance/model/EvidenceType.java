package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ComplianceEvidence.type} union (see
 * {@code src/types/compliance.types.ts}):
 * {@code 'document' | 'screenshot' | 'log' | 'report' | 'policy' | 'procedure'}.
 */
public enum EvidenceType {

    DOCUMENT("document"),
    SCREENSHOT("screenshot"),
    LOG("log"),
    REPORT("report"),
    POLICY("policy"),
    PROCEDURE("procedure");

    private final String value;

    EvidenceType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static EvidenceType fromValue(String value) {
        for (EvidenceType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown evidence type: " + value);
    }
}
