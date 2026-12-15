package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code AssetStatus} union (see {@code src/types/asset.types.ts}):
 * {@code 'active' | 'inactive' | 'maintenance' | 'decommissioned' | 'unknown'}.
 */
public enum AssetStatus {

    ACTIVE("active"),
    INACTIVE("inactive"),
    MAINTENANCE("maintenance"),
    DECOMMISSIONED("decommissioned"),
    UNKNOWN("unknown");

    private final String value;

    AssetStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AssetStatus fromValue(String value) {
        for (AssetStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown asset status: " + value);
    }
}
