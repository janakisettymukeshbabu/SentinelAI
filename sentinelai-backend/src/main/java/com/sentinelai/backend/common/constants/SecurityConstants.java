package com.sentinelai.backend.common.constants;

/**
 * Security-related constants.
 *
 * <p>This is a scaffold: no authentication logic is wired yet. These constants
 * exist so the eventual Auth module (and every module after it) references a
 * single source of truth for header names, public paths, and role/permission
 * literals instead of scattering magic strings.</p>
 */
public final class SecurityConstants {

    private SecurityConstants() {
        // utility class
    }

    public static final String AUTH_HEADER = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer ";

    /**
     * Endpoints that must remain publicly reachable once real authentication
     * is switched on (Swagger, health checks, and future auth endpoints).
     * Referenced by {@code SecurityConfig} so the permit-list has one home.
     */
    public static final String[] PUBLIC_ENDPOINTS = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/health",
            "/actuator/info",
            "/api/v1/auth/login",
            "/api/v1/auth/employee/login",
            "/api/v1/auth/solver/login",
            "/api/v1/auth/firebase",
            "/api/v1/auth/refresh-token",
            "/api/v1/auth/logout",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/oauth2/**"
    };

    // --- Roles (mirrors frontend UserRole union in common.types.ts) ---
    public static final String ROLE_SUPER_ADMIN = "super_admin";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_SECURITY_ANALYST = "security_analyst";
    public static final String ROLE_COMPLIANCE_OFFICER = "compliance_officer";
    public static final String ROLE_EXECUTIVE = "executive";
    public static final String ROLE_READ_ONLY = "read_only";
    public static final String ROLE_SOC_ANALYST = "soc_analyst";

    // --- Permissions (mirrors AuthUser.permissions[] in auth.types.ts) ---
    public static final String PERMISSION_READ = "read";
    public static final String PERMISSION_WRITE = "write";
    public static final String PERMISSION_ADMIN = "admin";
    public static final String PERMISSION_COMPLIANCE = "compliance";
    public static final String PERMISSION_RISK = "risk";
    public static final String PERMISSION_AUDIT = "audit";
}
