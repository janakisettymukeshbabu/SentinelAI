package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code SoftwareItem.licenseStatus} union (see
 * {@code src/types/asset.types.ts}): {@code 'licensed' | 'unlicensed' | 'expired' | 'unknown'}.
 */
public enum LicenseStatus {

    LICENSED("licensed"),
    UNLICENSED("unlicensed"),
    EXPIRED("expired"),
    UNKNOWN("unknown");

    private final String value;

    LicenseStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static LicenseStatus fromValue(String value) {
        for (LicenseStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown license status: " + value);
    }
}
