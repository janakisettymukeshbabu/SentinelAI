package com.sentinelai.backend.compliance.model;

/**
 * Mirrors the frontend's {@code ComplianceFramework} union exactly (see
 * {@code src/types/compliance.types.ts}). Unlike this module's other enums,
 * the wire values are mixed-case/underscored exactly as declared on the
 * frontend (e.g. {@code "PCI_DSS"}), not lowercase-snake - {@link #getValue()}
 * returns the literal frontend string for each constant.
 */
public enum ComplianceFramework {

    ISO27001("ISO27001"),
    SOC2("SOC2"),
    NIST("NIST"),
    GDPR("GDPR"),
    PCI_DSS("PCI_DSS"),
    HIPAA("HIPAA"),
    CIS("CIS"),
    CMMC("CMMC");

    private final String value;

    ComplianceFramework(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ComplianceFramework fromValue(String value) {
        for (ComplianceFramework framework : values()) {
            if (framework.value.equalsIgnoreCase(value)) {
                return framework;
            }
        }
        throw new IllegalArgumentException("Unknown compliance framework: " + value);
    }
}
