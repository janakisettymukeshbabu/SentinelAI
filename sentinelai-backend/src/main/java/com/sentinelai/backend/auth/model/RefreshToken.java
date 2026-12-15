package com.sentinelai.backend.auth.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * A single issued refresh token, identified only by the SHA-256 hash of its
 * raw value ({@link com.sentinelai.backend.common.util.TokenHasher}). The raw
 * token is returned to the client exactly once (in {@code AuthResponseDto})
 * and never stored.
 *
 * <p>Deliberately does <strong>not</strong> extend {@code BaseEntity}: refresh
 * tokens are ephemeral credentials, not audited business records, and don't
 * need {@code createdBy}/soft-delete semantics - they're revoked
 * (hard boolean flag) or simply expire.</p>
 *
 * <p><strong>Rotation policy:</strong> to match the frontend's
 * {@code refreshToken(): Promise<{accessToken, expiresAt}>} contract exactly
 * (it has no field for a replacement refresh token), refresh tokens are
 * <em>not</em> rotated on each use - the same token remains valid, reusable,
 * until its own expiry or an explicit logout/password-reset revokes it. See
 * {@code AuthServiceImpl.refreshAccessToken}.</p>
 */
@Document(collection = "refresh_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

    @Id
    private String id;

    @Indexed(unique = true)
    private String tokenHash;

    @Indexed
    private String userId;

    private Instant expiresAt;

    private boolean revoked;

    @CreatedDate
    private Instant createdAt;

    public boolean isExpired(Instant now) {
        return expiresAt == null || expiresAt.isBefore(now);
    }

    public boolean isUsable(Instant now) {
        return !revoked && !isExpired(now);
    }
}
