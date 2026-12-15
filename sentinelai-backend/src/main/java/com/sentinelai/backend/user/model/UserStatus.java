package com.sentinelai.backend.user.model;

/**
 * Mirrors the frontend's {@code User.status} literal union (see
 * {@code src/types/common.types.ts}): {@code 'active' | 'inactive' | 'locked'}.
 */
public enum UserStatus {

    ACTIVE("active"),
    INACTIVE("inactive"),
    LOCKED("locked");

    private final String value;

    UserStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static UserStatus fromValue(String value) {
        for (UserStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown user status: " + value);
    }
}
