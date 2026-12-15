package com.sentinelai.backend.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Issues and validates the platform's stateless JWTs.
 *
 * <p>Two distinct token "types" are minted, distinguished by a {@code type}
 * claim so one can never be replayed as the other:
 * <ul>
 *   <li>{@code access} - short-lived (see {@code app.security.jwt.access-token-expiration-ms}),
 *       sent as {@code Authorization: Bearer <token>} on every authenticated request,
 *       validated by {@link JwtAuthenticationFilter}.</li>
 *   <li>{@code mfa_challenge} - very short-lived (5 minutes), returned to the client
 *       as {@code AuthResponse.mfaToken} when a login requires MFA. It is <em>not</em>
 *       accepted by {@link JwtAuthenticationFilter} for ordinary API access - only
 *       {@code AuthServiceImpl.verifyMfa} parses it, via {@link #parseMfaChallengeToken}.</li>
 * </ul>
 * Refresh tokens are deliberately <strong>not</strong> JWTs - see
 * {@code auth.model.RefreshToken} for why (opaque, hashed, revocable).</p>
 */
@Component
public class JwtTokenProvider {

    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_PERMISSIONS = "permissions";
    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_MFA_CHALLENGE = "mfa_challenge";
    private static final long MFA_CHALLENGE_EXPIRATION_MS = 5 * 60 * 1000L; // 5 minutes
    private static final String PLACEHOLDER_SECRET_PREFIX = "CHANGE_ME";

    private final JwtProperties jwtProperties;
    private final Environment environment;

    private SecretKey signingKey;

    @Autowired
    public JwtTokenProvider(JwtProperties jwtProperties, @Nullable Environment environment) {
        this.jwtProperties = jwtProperties;
        this.environment = environment;
    }

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this(jwtProperties, null);
    }

    @PostConstruct
    public void init() {
        String secret = jwtProperties.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret must be configured via JWT_SECRET environment variable.");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes (256 bits) for HMAC-SHA signing.");
        }
        boolean isProdProfile = environment != null && environment.acceptsProfiles(Profiles.of("prod", "production"));
        if (isProdProfile && secret.startsWith(PLACEHOLDER_SECRET_PREFIX)) {
            throw new IllegalStateException("Production profile cannot start with placeholder JWT_SECRET.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Issues a short-lived access token identifying the given principal.
     * Consumed by {@link JwtAuthenticationFilter} on every subsequent request.
     */
    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(jwtProperties.getAccessTokenExpirationMs());

        return Jwts.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(principal.getId())
                .claim(CLAIM_TYPE, TOKEN_TYPE_ACCESS)
                .claim(CLAIM_EMAIL, principal.getEmail())
                .claim(CLAIM_ROLE, roleAuthority(principal))
                .claim(CLAIM_PERMISSIONS, permissionAuthorities(principal))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Instant getAccessTokenExpiry() {
        return Instant.now().plusMillis(jwtProperties.getAccessTokenExpirationMs());
    }

    /**
     * Issues the short-lived, single-purpose token handed back to the client
     * when {@code AuthServiceImpl.login} determines the user must complete
     * MFA. Carries only the user id - no role/permission/email claims, since
     * the holder is not yet authenticated.
     */
    public String generateMfaChallengeToken(String userId) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(MFA_CHALLENGE_EXPIRATION_MS);

        return Jwts.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(userId)
                .claim(CLAIM_TYPE, TOKEN_TYPE_MFA_CHALLENGE)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Validates and parses an access token. Returns the claims if - and only
     * if - the token is well-formed, unexpired, correctly signed, and has
     * {@code type=access}. Any other outcome throws {@link JwtException}.
     */
    public Claims parseAccessToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("Token is null or empty");
        }
        Claims claims = parseAnyToken(token);
        if (!TOKEN_TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class))) {
            throw new JwtException("Token is not an access token");
        }
        if (claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JwtException("Token subject is missing");
        }
        return claims;
    }

    /**
     * Validates and parses an MFA challenge token. Only
     * {@code AuthServiceImpl.verifyMfa} should call this - it deliberately
     * rejects access tokens even though both are signed with the same key.
     */
    public Claims parseMfaChallengeToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("Token is null or empty");
        }
        Claims claims = parseAnyToken(token);
        if (!TOKEN_TYPE_MFA_CHALLENGE.equals(claims.get(CLAIM_TYPE, String.class))) {
            throw new JwtException("Token is not an MFA challenge token");
        }
        return claims;
    }

    public boolean isValidAccessToken(String token) {
        try {
            parseAccessToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parseAnyToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("Token is null or empty");
        }
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            throw new JwtException("Token has expired");
        } catch (Exception ex) {
            throw new JwtException("Invalid or malformed token");
        }
    }

    @SuppressWarnings("unchecked")
    private String roleAuthority(UserPrincipal principal) {
        return principal.getAuthorities().stream()
                .map(Object::toString)
                .filter(a -> a.startsWith("ROLE_"))
                .findFirst()
                .orElse("");
    }

    private List<String> permissionAuthorities(UserPrincipal principal) {
        return principal.getAuthorities().stream()
                .map(Object::toString)
                .filter(a -> !a.startsWith("ROLE_"))
                .toList();
    }
}
