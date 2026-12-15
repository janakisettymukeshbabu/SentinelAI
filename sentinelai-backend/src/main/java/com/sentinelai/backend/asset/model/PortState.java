package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code NetworkPort.state} union (see
 * {@code src/types/asset.types.ts}): {@code 'open' | 'closed' | 'filtered'}.
 */
public enum PortState {

    OPEN("open"),
    CLOSED("closed"),
    FILTERED("filtered");

    private final String value;

    PortState(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static PortState fromValue(String value) {
        for (PortState state : values()) {
            if (state.value.equalsIgnoreCase(value)) {
                return state;
            }
        }
        throw new IllegalArgumentException("Unknown port state: " + value);
    }
}
