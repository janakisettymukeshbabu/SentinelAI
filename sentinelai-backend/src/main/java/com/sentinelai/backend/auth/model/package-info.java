/**
 * Ephemeral, non-audited persistence models specific to authentication:
 * {@code RefreshToken} and {@code PasswordResetToken}. Both store only a
 * SHA-256 hash of their opaque token value, never the raw token itself.
 */
package com.sentinelai.backend.auth.model;
