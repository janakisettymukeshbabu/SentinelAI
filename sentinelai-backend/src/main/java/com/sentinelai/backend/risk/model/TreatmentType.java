package com.sentinelai.backend.risk.model;

/**
 * Mirrors the frontend's {@code RiskTreatment.type} union (see
 * {@code src/types/risk.types.ts}): {@code 'mitigate' | 'transfer' | 'accept' | 'avoid'}.
 */
public enum TreatmentType {

    MITIGATE("mitigate"),
    TRANSFER("transfer"),
    ACCEPT("accept"),
    AVOID("avoid");

    private final String value;

    TreatmentType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static TreatmentType fromValue(String value) {
        for (TreatmentType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown treatment type: " + value);
    }
}
