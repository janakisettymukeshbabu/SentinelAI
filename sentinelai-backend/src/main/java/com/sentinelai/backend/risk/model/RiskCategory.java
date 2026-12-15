package com.sentinelai.backend.risk.model;

/**
 * Mirrors the frontend's {@code RiskCategory} union exactly (see
 * {@code src/types/risk.types.ts}):
 * {@code 'technical' | 'operational' | 'compliance' | 'strategic' | 'financial' | 'reputational'}.
 */
public enum RiskCategory {

    TECHNICAL("technical"),
    OPERATIONAL("operational"),
    COMPLIANCE("compliance"),
    STRATEGIC("strategic"),
    FINANCIAL("financial"),
    REPUTATIONAL("reputational");

    private final String value;

    RiskCategory(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RiskCategory fromValue(String value) {
        for (RiskCategory category : values()) {
            if (category.value.equalsIgnoreCase(value)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown risk category: " + value);
    }
}
