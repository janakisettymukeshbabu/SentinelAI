/**
 * Module 1 - Authentication: login, MFA verification, refresh-token
 * exchange, logout, and forgot/reset password, plus the DTOs and mapper that
 * keep the wire format identical to the frontend's {@code auth.types.ts}.
 *
 * <p>JWT issuance/validation and the {@code UserDetails}/security-filter
 * types this module depends on live in {@code common.security}, since they
 * are shared infrastructure every future module's {@code @PreAuthorize}
 * checks also rely on.</p>
 */
package com.sentinelai.backend.auth;
