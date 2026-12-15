package com.sentinelai.backend.user.model;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Default {@link Permission} set granted per {@link UserRole} when a user is
 * provisioned without an explicit permission list.
 *
 * <p>These mappings are a sensible starting point (not specified by the
 * frontend, which only ever receives the resolved {@code permissions[]}
 * array) and can be revisited once the Administration module exposes
 * role/permission management UI - nothing downstream depends on these exact
 * defaults beyond initial user provisioning.</p>
 */
public final class RoleDefaults {

    private static final Map<UserRole, Set<Permission>> DEFAULTS = new EnumMap<>(UserRole.class);

    static {
        DEFAULTS.put(UserRole.SUPER_ADMIN, EnumSet.allOf(Permission.class));
        DEFAULTS.put(UserRole.ADMIN, EnumSet.allOf(Permission.class));
        DEFAULTS.put(UserRole.SECURITY_ANALYST, EnumSet.of(Permission.READ, Permission.WRITE, Permission.RISK));
        DEFAULTS.put(UserRole.COMPLIANCE_OFFICER, EnumSet.of(Permission.READ, Permission.WRITE, Permission.COMPLIANCE, Permission.AUDIT));
        DEFAULTS.put(UserRole.EXECUTIVE, EnumSet.of(Permission.READ));
        DEFAULTS.put(UserRole.READ_ONLY, EnumSet.of(Permission.READ));
        DEFAULTS.put(UserRole.SOC_ANALYST, EnumSet.of(Permission.READ, Permission.WRITE));
        DEFAULTS.put(UserRole.EMPLOYEE, EnumSet.of(Permission.READ, Permission.WRITE));
        DEFAULTS.put(UserRole.ISSUE_SOLVER, EnumSet.of(Permission.READ, Permission.WRITE));
    }

    private RoleDefaults() {
        // utility class
    }

    public static Set<Permission> forRole(UserRole role) {
        return EnumSet.copyOf(DEFAULTS.getOrDefault(role, EnumSet.of(Permission.READ)));
    }
}
