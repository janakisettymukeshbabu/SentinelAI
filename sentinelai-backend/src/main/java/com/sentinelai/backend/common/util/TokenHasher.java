package com.sentinelai.backend.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Generates cryptographically random opaque tokens and hashes them for
 * storage. Used for refresh tokens and password-reset tokens: the raw token
 * is handed to the client exactly once and never persisted - only its
 * SHA-256 hash is stored, so a database read can never yield a usable token.
 */
public final class TokenHasher {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 32; // 256-bit

    private TokenHasher() {
        // utility class
    }

    /** Generates a new random, URL-safe opaque token. */
    public static String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Hashes a token for storage/comparison. Never reversible. */
    public static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException ex) {
            // SHA-256 is guaranteed present on every standard JVM; this is unreachable.
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
