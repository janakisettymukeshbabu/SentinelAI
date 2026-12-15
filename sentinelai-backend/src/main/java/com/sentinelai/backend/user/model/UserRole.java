package com.sentinelai.backend.user.model;

/**
 * Mirrors the frontend's {@code UserRole} union exactly (see
 * {@code src/types/common.types.ts}):
 * <pre>
 * type UserRole = 'super_admin' | 'admin' | 'security_analyst'
 *   | 'compliance_officer' | 'executive' | 'read_only' | 'soc_analyst';
 * </pre>
 *
 * <p>The entity/persistence layer uses this enum (Spring Data Mongo persists
 * it as {@code name()}, e.g. {@code "SUPER_ADMIN"}). The REST layer never
 * exposes the enum directly - {@code AuthUserMapper} converts to/from the
 * lowercase-snake wire value via {@link #getValue()} / {@link #fromValue(String)}
 * so entity and DTO can evolve independently.</p>
 */
public enum UserRole {

    SUPER_ADMIN("super_admin"),
    ADMIN("admin"),
    SECURITY_ANALYST("security_analyst"),
    COMPLIANCE_OFFICER("compliance_officer"),
    EXECUTIVE("executive"),
    READ_ONLY("read_only"),
    SOC_ANALYST("soc_analyst"),
    EMPLOYEE("employee"),
    ISSUE_SOLVER("issue_solver");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static UserRole fromValue(String value) {
        for (UserRole role : values()) {
            if (role.value.equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown user role: " + value);
    }
}
