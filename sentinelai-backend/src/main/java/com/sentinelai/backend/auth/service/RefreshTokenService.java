package com.sentinelai.backend.auth.service;

import com.sentinelai.backend.auth.model.RefreshToken;

import java.time.Instant;

/**
 * Encapsulates the opaque-refresh-token lifecycle so {@code AuthServiceImpl}
 * doesn't deal with hashing/persistence details directly.
 */
public interface RefreshTokenService {

    /**
     * Issues a new refresh token for the given user and persists its hash.
     * @return the raw token - this is the only time it is ever available;
     *         only its hash is stored.
     */
    String issue(String userId);

    /**
     * Resolves a raw refresh token to its persisted record, verifying it is
     * unexpired and unrevoked.
     * @throws com.sentinelai.backend.common.exception.UnauthorizedException if invalid, expired, or revoked
     */
    RefreshToken validate(String rawToken);

    /** Revokes a single refresh token (used on logout). */
    void revoke(String rawToken);

    /** Revokes every refresh token issued to a user (used on password reset). */
    void revokeAllForUser(String userId);

    Instant expiryFor(RefreshToken refreshToken);
}
