/**
 * {@code AuthService} (login/MFA/refresh/logout/forgot-reset-password),
 * {@code RefreshTokenService} (opaque refresh-token lifecycle), and the
 * {@code MfaCodeVerifier} seam where a real OTP provider will plug in later
 * (only a {@code NoOpMfaCodeVerifier} scaffold exists today).
 */
package com.sentinelai.backend.auth.service;
