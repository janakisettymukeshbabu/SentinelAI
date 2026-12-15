package com.sentinelai.backend.user.model;

import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * The persisted user account. Backs both Spring Security authentication
 * ({@code UserPrincipal} wraps this) and the frontend-facing
 * {@code AuthUserDto}/{@code UserDto} (mapped via {@code AuthUserMapper}).
 *
 * <p>The plaintext password never leaves this class - only {@link #passwordHash}
 * is persisted, and it is deliberately never part of any response DTO.</p>
 */
@Document(collection = "users")
@Getter
@Setter
public class User extends BaseEntity {

    @Indexed(unique = true)
    private String email;

    private String name;

    private AuthProvider provider = AuthProvider.LOCAL;

    private String providerId;

    /** BCrypt hash - never serialized to any API response. */
    private String passwordHash;

    private UserRole role;

    private Set<Permission> permissions = new HashSet<>();

    private String avatar;

    private String department;

    private UserStatus status = UserStatus.ACTIVE;

    // --- MFA ---

    private boolean mfaEnabled = false;

    private MfaMethod mfaMethod;

    /**
     * Reserved for a future TOTP secret (or provider-specific identifier for
     * SMS/email OTP). Unused while {@code MfaCodeVerifier} has no real
     * provider wired - see {@code auth.service.NoOpMfaCodeVerifier}.
     */
    private String mfaSecret;

    // --- Login/lockout bookkeeping ---

    private Set<String> fcmTokens = new HashSet<>();

    private Instant lastLogin;

    private int failedLoginAttempts = 0;

    private Instant lockedUntil;

    @Field("email_lower")
    @Indexed
    private String emailLower;

    /**
     * Keeps {@link #emailLower} in sync so {@code UserRepository} can do
     * case-insensitive lookups via an indexed exact-match query instead of a
     * regex scan.
     */
    public void setEmail(String email) {
        this.email = email;
        this.emailLower = email == null ? null : email.toLowerCase();
    }
}
