package com.sentinelai.backend.auth.oauth2;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.auth.oauth2.GooglePublicKeysManager;
import com.google.api.client.json.gson.GsonFactory;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FirebaseTokenVerifierTest {

    private static final String FIREBASE_PROJECT_ID = "sentine-ai-75ad5";
    private static final String FIREBASE_ISSUER = "https://securetoken.google.com/" + FIREBASE_PROJECT_ID;
    private static final String GOOGLE_WEB_CLIENT_ID = "511188973549-n1njejb8foka91apftugf0ic4p3l3gt7.apps.googleusercontent.com";
    private static final String GOOGLE_ANDROID_CLIENT_ID = "511188973549-q6qshu7vigs7rjqrj3ju4qkobj5orlpj.apps.googleusercontent.com";

    private static KeyPair trustedRsaKeyPair;
    private static KeyPair attackerRsaKeyPair;

    @BeforeAll
    static void generateKeyPairs() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        trustedRsaKeyPair = kpg.generateKeyPair();
        attackerRsaKeyPair = kpg.generateKeyPair();
    }

    private GoogleIdTokenVerifier buildTestGoogleVerifier(Set<String> allowedClientIds) throws Exception {
        GooglePublicKeysManager keysManager = mock(GooglePublicKeysManager.class);
        when(keysManager.getJsonFactory()).thenReturn(GsonFactory.getDefaultInstance());
        when(keysManager.getPublicKeys()).thenReturn(List.of(trustedRsaKeyPair.getPublic()));
        return new GoogleIdTokenVerifier.Builder(keysManager)
                .setIssuers(List.of("https://accounts.google.com", "accounts.google.com"))
                .setAudience(allowedClientIds)
                .build();
    }

    private String signJwt(KeyPair keyPair, String issuer, Object audience, String subject, String email, Boolean emailVerified, Instant expiresAt) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(subject)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiresAt))
                .claim("email", email)
                .claim("name", "Test User");

        if (audience instanceof String audStr) {
            builder.audience(audStr);
        } else if (audience instanceof List<?> audList) {
            builder.audience(audList.stream().map(String::valueOf).toList());
        }
        if (emailVerified != null) {
            builder.claim("email_verified", emailVerified);
        }

        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-kid-1").build(),
                builder.build()
        );
        jwt.sign(new RSASSASigner((RSAPrivateKey) keyPair.getPrivate()));
        return jwt.serialize();
    }

    @Test
    @DisplayName("Valid Firebase ID token passes official FirebaseAuth verifier with exact issuer, audience, and verified email")
    void validFirebaseTokenSucceeds() throws Exception {
        FirebaseToken firebaseToken = mock(FirebaseToken.class);
        when(firebaseToken.getUid()).thenReturn("firebase-uid-123");
        when(firebaseToken.getIssuer()).thenReturn(FIREBASE_ISSUER);
        when(firebaseToken.getEmail()).thenReturn("employee@sentinelai.com");
        when(firebaseToken.isEmailVerified()).thenReturn(true);
        when(firebaseToken.getName()).thenReturn("Employee One");
        when(firebaseToken.getClaims()).thenReturn(Map.of(
                "aud", FIREBASE_PROJECT_ID,
                "iss", FIREBASE_ISSUER,
                "sub", "firebase-uid-123",
                "email", "employee@sentinelai.com",
                "email_verified", true
        ));

        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                Set.of(GOOGLE_WEB_CLIENT_ID),
                token -> firebaseToken,
                buildTestGoogleVerifier(Set.of(GOOGLE_WEB_CLIENT_ID))
        );

        String rawToken = signJwt(
                trustedRsaKeyPair,
                FIREBASE_ISSUER,
                FIREBASE_PROJECT_ID,
                "firebase-uid-123",
                "employee@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        JWTClaimsSet result = verifier.verifyIdToken(rawToken);
        assertEquals("firebase-uid-123", result.getSubject());
        assertEquals(FIREBASE_ISSUER, result.getIssuer());
        assertEquals("employee@sentinelai.com", result.getStringClaim("email"));
        assertTrue(result.getBooleanClaim("email_verified"));
    }

    @Test
    @DisplayName("Firebase ID token with mismatched project ID issuer is rejected before trusting claims")
    void firebaseTokenWrongProjectIssuerRejected() throws Exception {
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                Set.of(GOOGLE_WEB_CLIENT_ID),
                token -> fail("FirebaseAuth should not be invoked for another project's issuer"),
                buildTestGoogleVerifier(Set.of(GOOGLE_WEB_CLIENT_ID))
        );

        String wrongProjectToken = signJwt(
                trustedRsaKeyPair,
                "https://securetoken.google.com/other-firebase-project",
                "other-firebase-project",
                "uid-1",
                "attacker@evil.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(wrongProjectToken));
        assertTrue(ex.getMessage().contains("Unsupported or untrusted token issuer"));
    }

    @Test
    @DisplayName("Firebase ID token with mismatched audience claim is rejected")
    void firebaseTokenWrongAudienceRejected() throws Exception {
        FirebaseToken firebaseToken = mock(FirebaseToken.class);
        when(firebaseToken.getIssuer()).thenReturn(FIREBASE_ISSUER);
        when(firebaseToken.getClaims()).thenReturn(Map.of(
                "aud", "different-project-id",
                "iss", FIREBASE_ISSUER
        ));

        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                Set.of(),
                token -> firebaseToken,
                null
        );

        String rawToken = signJwt(
                trustedRsaKeyPair,
                FIREBASE_ISSUER,
                FIREBASE_PROJECT_ID,
                "uid-1",
                "emp@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(rawToken));
        assertEquals("Invalid Firebase token audience", ex.getMessage());
    }

    @Test
    @DisplayName("Firebase ID token with unverified email is rejected")
    void firebaseTokenUnverifiedEmailRejected() throws Exception {
        FirebaseToken firebaseToken = mock(FirebaseToken.class);
        when(firebaseToken.getUid()).thenReturn("uid-1");
        when(firebaseToken.getIssuer()).thenReturn(FIREBASE_ISSUER);
        when(firebaseToken.getEmail()).thenReturn("unverified@sentinelai.com");
        when(firebaseToken.isEmailVerified()).thenReturn(false);
        when(firebaseToken.getClaims()).thenReturn(Map.of(
                "aud", FIREBASE_PROJECT_ID,
                "iss", FIREBASE_ISSUER
        ));

        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                Set.of(),
                token -> firebaseToken,
                null
        );

        String rawToken = signJwt(
                trustedRsaKeyPair,
                FIREBASE_ISSUER,
                FIREBASE_PROJECT_ID,
                "uid-1",
                "unverified@sentinelai.com",
                false,
                Instant.now().plusSeconds(3600)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(rawToken));
        assertEquals("Email address in Firebase ID token is not verified", ex.getMessage());
    }

    @Test
    @DisplayName("FirebaseAuthException (expired/invalid signature/revoked) rejects token cleanly")
    void firebaseAuthExceptionRejected() throws Exception {
        FirebaseAuthException authEx = mock(FirebaseAuthException.class);
        when(authEx.getMessage()).thenReturn("Firebase ID token has expired");

        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                Set.of(),
                token -> { throw authEx; },
                null
        );

        String rawToken = signJwt(
                trustedRsaKeyPair,
                FIREBASE_ISSUER,
                FIREBASE_PROJECT_ID,
                "uid-1",
                "emp@sentinelai.com",
                true,
                Instant.now().minusSeconds(60)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(rawToken));
        assertEquals("Invalid or expired Firebase ID token", ex.getMessage());
    }

    @Test
    @DisplayName("Valid Google OAuth ID token (https://accounts.google.com) passes official GoogleIdTokenVerifier")
    void validGoogleOAuthTokenHttpsIssuerSucceeds() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID, GOOGLE_ANDROID_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> fail("FirebaseAuth must not be called for Google OAuth tokens"),
                buildTestGoogleVerifier(allowedClientIds)
        );

        String googleToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com",
                GOOGLE_WEB_CLIENT_ID,
                "google-sub-123",
                "employee@gmail.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        JWTClaimsSet result = verifier.verifyIdToken(googleToken);
        assertEquals("google-sub-123", result.getSubject());
        assertEquals("https://accounts.google.com", result.getIssuer());
        assertEquals(List.of(GOOGLE_WEB_CLIENT_ID), result.getAudience());
        assertEquals("employee@gmail.com", result.getStringClaim("email"));
        assertTrue(result.getBooleanClaim("email_verified"));
    }

    @Test
    @DisplayName("Valid Google OAuth ID token (accounts.google.com without https) matching Android client ID passes")
    void validGoogleOAuthTokenNoSchemeIssuerSucceeds() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID, GOOGLE_ANDROID_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> fail("FirebaseAuth must not be called for Google OAuth tokens"),
                buildTestGoogleVerifier(allowedClientIds)
        );

        String googleToken = signJwt(
                trustedRsaKeyPair,
                "accounts.google.com",
                GOOGLE_ANDROID_CLIENT_ID,
                "google-sub-456",
                "mobile.emp@gmail.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        JWTClaimsSet result = verifier.verifyIdToken(googleToken);
        assertEquals("google-sub-456", result.getSubject());
        assertEquals("accounts.google.com", result.getIssuer());
        assertEquals("mobile.emp@gmail.com", result.getStringClaim("email"));
    }

    @Test
    @DisplayName("Google OAuth ID token is rejected when no Google client IDs are configured (fail-closed)")
    void googleOAuthTokenRejectedWhenUnconfigured() throws Exception {
        Set<String> parsedEmpty = FirebaseTokenVerifier.parseAllowedClientIds("", "change-me");
        assertTrue(parsedEmpty.isEmpty());

        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                parsedEmpty,
                token -> null,
                null
        );

        String googleToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com",
                GOOGLE_WEB_CLIENT_ID,
                "google-sub-123",
                "employee@gmail.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(googleToken));
        assertTrue(ex.getMessage().contains("not configured"));
    }

    @Test
    @DisplayName("Google OAuth ID token signed with attacker key fails official signature verification")
    void googleOAuthTokenInvalidSignatureRejected() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> null,
                buildTestGoogleVerifier(allowedClientIds)
        );

        String forgedToken = signJwt(
                attackerRsaKeyPair,
                "https://accounts.google.com",
                GOOGLE_WEB_CLIENT_ID,
                "google-sub-123",
                "admin@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(forgedToken));
    }

    @Test
    @DisplayName("Google OAuth ID token with wrong audience (issued for another app) is rejected")
    void googleOAuthTokenWrongAudienceRejected() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> null,
                buildTestGoogleVerifier(allowedClientIds)
        );

        String otherAppToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com",
                "999999999999-thirdpartyapp.apps.googleusercontent.com",
                "google-sub-123",
                "employee@gmail.com",
                true,
                Instant.now().plusSeconds(3600)
        );

        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(otherAppToken));
    }

    @Test
    @DisplayName("Expired Google OAuth ID token is rejected")
    void expiredGoogleOAuthTokenRejected() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> null,
                buildTestGoogleVerifier(allowedClientIds)
        );

        String expiredToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com",
                GOOGLE_WEB_CLIENT_ID,
                "google-sub-123",
                "employee@gmail.com",
                true,
                Instant.now().minusSeconds(600)
        );

        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(expiredToken));
    }

    @Test
    @DisplayName("Google OAuth ID token with unverified email is rejected")
    void googleOAuthTokenUnverifiedEmailRejected() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> null,
                buildTestGoogleVerifier(allowedClientIds)
        );

        String unverifiedToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com",
                GOOGLE_WEB_CLIENT_ID,
                "google-sub-123",
                "employee@gmail.com",
                false,
                Instant.now().plusSeconds(3600)
        );

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(unverifiedToken));
        assertEquals("Email address in Google ID token is not verified", ex.getMessage());
    }

    @Test
    @DisplayName("Unknown or spoofed issuers (substring tricks, blank, malformed tokens) are rejected")
    void unknownAndSpoofedIssuersRejected() throws Exception {
        Set<String> allowedClientIds = Set.of(GOOGLE_WEB_CLIENT_ID);
        FirebaseTokenVerifier verifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                allowedClientIds,
                token -> fail("Must not invoke FirebaseAuth"),
                buildTestGoogleVerifier(allowedClientIds)
        );

        // Spoofed subdomain containing "accounts.google.com" as substring
        String spoofedSubdomainToken = signJwt(
                trustedRsaKeyPair,
                "https://accounts.google.com.attacker.example",
                GOOGLE_WEB_CLIENT_ID,
                "sub-1",
                "victim@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );
        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(spoofedSubdomainToken));

        // Arbitrary unknown issuer
        String unknownIssuerToken = signJwt(
                trustedRsaKeyPair,
                "https://evil-idp.example.com",
                FIREBASE_PROJECT_ID,
                "sub-1",
                "victim@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );
        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(unknownIssuerToken));

        // Missing/null/blank/malformed tokens
        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken(null));
        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken("  "));
        assertThrows(UnauthorizedException.class, () -> verifier.verifyIdToken("not-a-jwt"));
    }

    @Test
    @DisplayName("Default production constructor initializes safely without FirebaseApp active and fails closed on Firebase tokens")
    void uninitializedFirebaseAppFailsClosed() throws Exception {
        if (!FirebaseApp.getApps().isEmpty()) {
            return; // When Spring context is not active in unit test, verify fail-closed behavior
        }
        FirebaseTokenVerifier defaultVerifier = new FirebaseTokenVerifier(
                FIREBASE_PROJECT_ID,
                "",
                "change-me"
        );
        String firebaseToken = signJwt(
                trustedRsaKeyPair,
                FIREBASE_ISSUER,
                FIREBASE_PROJECT_ID,
                "uid-1",
                "emp@sentinelai.com",
                true,
                Instant.now().plusSeconds(3600)
        );
        assertThrows(UnauthorizedException.class, () -> defaultVerifier.verifyIdToken(firebaseToken));
    }
}
