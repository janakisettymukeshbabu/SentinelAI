package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code NetworkPort.protocol} union (see
 * {@code src/types/asset.types.ts}): {@code 'TCP' | 'UDP'}.
 *
 * <p>Unlike this module's other enums, the wire value is upper-case, matching
 * the frontend literal exactly - {@link #getValue()} returns {@code name()}.</p>
 */
public enum NetworkProtocol {

    TCP,
    UDP;

    public String getValue() {
        return name();
    }

    public static NetworkProtocol fromValue(String value) {
        return NetworkProtocol.valueOf(value.toUpperCase());
    }
}
