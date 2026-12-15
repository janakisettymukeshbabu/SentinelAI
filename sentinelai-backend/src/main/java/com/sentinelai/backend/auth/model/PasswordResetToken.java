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
 * A single issued password-reset token, identified only by the SHA-256 hash
 * of its raw value. Single-use: {@link #used} is set once redeemed, so a
 * captured (but already-spent) token/link can never be replayed.
 */
@Document(collection = "password_reset_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetToken {

    @Id
    private String id;

    @Indexed(unique = true)
    private String tokenHash;

    @Indexed
    private String userId;

    @Indexed(expireAfter = "0s")
    private Instant expiresAt;

    private boolean used;

    @CreatedDate
    private Instant createdAt;

    public boolean isUsable(Instant now) {
        return !used && expiresAt != null && expiresAt.isAfter(now);
    }
}
