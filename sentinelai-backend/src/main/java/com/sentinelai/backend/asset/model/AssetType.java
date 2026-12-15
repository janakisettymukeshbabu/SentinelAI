package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code AssetType} union exactly (see
 * {@code src/types/asset.types.ts}):
 * <pre>
 * type AssetType = 'server' | 'workstation' | 'network_device' | 'cloud_resource'
 *   | 'mobile' | 'iot' | 'application' | 'database';
 * </pre>
 */
public enum AssetType {

    SERVER("server"),
    WORKSTATION("workstation"),
    NETWORK_DEVICE("network_device"),
    CLOUD_RESOURCE("cloud_resource"),
    MOBILE("mobile"),
    IOT("iot"),
    APPLICATION("application"),
    DATABASE("database");

    private final String value;

    AssetType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AssetType fromValue(String value) {
        for (AssetType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown asset type: " + value);
    }
}
