package com.sentinelai.backend.reporting.model;

/**
 * Mirrors the report types shown on the frontend's
 * {@code ExecutiveReportsPage.tsx} Report Library
 * ("Quarterly", "Monthly", "Semi-Annual", "Weekly") plus {@code ANNUAL} and
 * {@code CUSTOM} for a complete real set - that page has no dedicated
 * types.ts/service.ts, so this enum is this module's own contract.
 */
public enum ReportType {

    WEEKLY("weekly"),
    MONTHLY("monthly"),
    QUARTERLY("quarterly"),
    SEMI_ANNUAL("semi_annual"),
    ANNUAL("annual"),
    CUSTOM("custom");

    private final String value;

    ReportType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ReportType fromValue(String value) {
        for (ReportType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown report type: " + value);
    }
}
