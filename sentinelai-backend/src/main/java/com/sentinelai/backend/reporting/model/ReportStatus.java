package com.sentinelai.backend.reporting.model;

/**
 * Report generation is synchronous in this module (see
 * {@code ReportServiceImpl.generate}), so every report reaches
 * {@code COMPLETED} or {@code FAILED} within the same request - but the
 * full lifecycle is modeled now so a future move to asynchronous generation
 * (for genuinely large reports) needs no schema change.
 */
public enum ReportStatus {

    GENERATING("generating"),
    COMPLETED("completed"),
    FAILED("failed");

    private final String value;

    ReportStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ReportStatus fromValue(String value) {
        for (ReportStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown report status: " + value);
    }
}
