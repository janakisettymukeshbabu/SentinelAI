package com.sentinelai.backend.incident.model;

/**
 * Mirrors the frontend's {@code TimelineEvent.type} union (see
 * {@code src/types/common.types.ts}): {@code 'info' | 'warning' | 'error' | 'success' | 'system'}.
 */
public enum TimelineEventType {

    INFO("info"),
    WARNING("warning"),
    ERROR("error"),
    SUCCESS("success"),
    SYSTEM("system");

    private final String value;

    TimelineEventType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static TimelineEventType fromValue(String value) {
        for (TimelineEventType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown timeline event type: " + value);
    }
}
