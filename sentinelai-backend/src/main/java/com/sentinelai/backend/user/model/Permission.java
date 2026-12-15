package com.sentinelai.backend.user.model;

/**
 * Mirrors the permission literals used by the frontend's
 * {@code AuthUser.permissions: string[]} (see {@code src/types/auth.types.ts})
 * and {@code common.constants.SecurityConstants.PERMISSION_*}.
 */
public enum Permission {

    READ("read"),
    WRITE("write"),
    ADMIN("admin"),
    COMPLIANCE("compliance"),
    RISK("risk"),
    AUDIT("audit");

    private final String value;

    Permission(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Permission fromValue(String value) {
        for (Permission permission : values()) {
            if (permission.value.equalsIgnoreCase(value)) {
                return permission;
            }
        }
        throw new IllegalArgumentException("Unknown permission: " + value);
    }
}
