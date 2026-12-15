package com.sentinelai.backend.auth.oauth2;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Verifies incoming Google OAuth ID tokens and Firebase ID tokens using the
 * official Google API Client ({@link GoogleIdTokenVerifier}) and Firebase Admin SDK
 * ({@link FirebaseAuth}) libraries.
 *
 * <p>Tokens are routed strictly by exact issuer match before verification:
 * <ul>
 *   <li>Firebase ID tokens: {@code https://securetoken.google.com/<firebaseProjectId>}</li>
 *   <li>Google OAuth ID tokens: {@code https://accounts.google.com} or {@code accounts.google.com}</li>
 * </ul>
 * Unknown or unconfigured issuers, missing/unverified emails, mismatched audiences,
 * invalid signatures, and expired tokens are unconditionally rejected.</p>
 */
@Service
public class FirebaseTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(FirebaseTokenVerifier.class);

    private static final String FIREBASE_ISSUER_PREFIX = "https://securetoken.google.com/";
    private static final Set<String> GOOGLE_ISSUERS = Set.of(
            "https://accounts.google.com",
            "accounts.google.com"
    );
    private static final String PLACEHOLDER_CLIENT_ID = "change-me";

    @FunctionalInterface
    interface FirebaseTokenVerifierDelegate {
        FirebaseToken verify(String idToken) throws FirebaseAuthException;
    }

    private final String firebaseProjectId;
    private final Set<String> allowedGoogleClientIds;
    private final FirebaseTokenVerifierDelegate firebaseVerifier;
    private final GoogleIdTokenVerifier googleIdTokenVerifier;

    @Autowired
    public FirebaseTokenVerifier(
            @Value("${app.firebase.project-id:sentine-ai-75ad5}") String firebaseProjectId,
            @Value("${app.google.allowed-client-ids:}") String googleAllowedClientIds,
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String oauth2GoogleClientId) {
        this(
                firebaseProjectId,
                parseAllowedClientIds(googleAllowedClientIds, oauth2GoogleClientId),
                token -> {
                    if (FirebaseApp.getApps().isEmpty()) {
                        throw new UnauthorizedException("Firebase Admin SDK is not initialized on the server");
                    }
                    return FirebaseAuth.getInstance().verifyIdToken(token);
                },
                null
        );
    }

    FirebaseTokenVerifier(
            String firebaseProjectId,
            Set<String> allowedGoogleClientIds,
            FirebaseTokenVerifierDelegate firebaseVerifier,
            @Nullable GoogleIdTokenVerifier customGoogleVerifier) {
        this.firebaseProjectId = firebaseProjectId != null ? firebaseProjectId.trim() : "";
        this.allowedGoogleClientIds = allowedGoogleClientIds != null
                ? Collections.unmodifiableSet(new LinkedHashSet<>(allowedGoogleClientIds))
                : Collections.emptySet();
        this.firebaseVerifier = firebaseVerifier;

        if (customGoogleVerifier != null) {
            this.googleIdTokenVerifier = customGoogleVerifier;
        } else if (!this.allowedGoogleClientIds.isEmpty()) {
            this.googleIdTokenVerifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance())
                    .setIssuers(Arrays.asList("https://accounts.google.com", "accounts.google.com"))
                    .setAudience(this.allowedGoogleClientIds)
                    .build();
        } else {
            this.googleIdTokenVerifier = null;
        }
    }

    public JWTClaimsSet verifyIdToken(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new UnauthorizedException("ID token is required");
        }

        String unverifiedIssuer;
        try {
            SignedJWT parsed = SignedJWT.parse(idToken);
            unverifiedIssuer = parsed.getJWTClaimsSet().getIssuer();
        } catch (Exception e) {
            throw new UnauthorizedException("Malformed ID token");
        }

        if (unverifiedIssuer == null || unverifiedIssuer.isBlank()) {
            throw new UnauthorizedException("ID token issuer is missing");
        }

        String expectedFirebaseIssuer = getExpectedFirebaseIssuer();
        if (expectedFirebaseIssuer != null && expectedFirebaseIssuer.equals(unverifiedIssuer)) {
            return verifyFirebaseToken(idToken, expectedFirebaseIssuer);
        }

        if (GOOGLE_ISSUERS.contains(unverifiedIssuer)) {
            return verifyGoogleOAuthToken(idToken);
        }

        log.warn("Rejected ID token with unsupported or untrusted issuer: {}", unverifiedIssuer);
        throw new UnauthorizedException("Unsupported or untrusted token issuer");
    }

    private JWTClaimsSet verifyFirebaseToken(String idToken, String expectedIssuer) {
        try {
            FirebaseToken decoded = firebaseVerifier.verify(idToken);
            if (decoded == null) {
                throw new UnauthorizedException("Firebase ID token verification returned null");
            }

            if (!expectedIssuer.equals(decoded.getIssuer())) {
                throw new UnauthorizedException("Invalid Firebase token issuer");
            }

            Map<String, Object> rawClaims = decoded.getClaims() != null ? decoded.getClaims() : Collections.emptyMap();
            if (!hasExpectedFirebaseAudience(rawClaims.get("aud"))) {
                throw new UnauthorizedException("Invalid Firebase token audience");
            }

            if (decoded.getUid() == null || decoded.getUid().isBlank()) {
                throw new UnauthorizedException("Firebase ID token subject is missing");
            }

            String email = decoded.getEmail();
            if (email == null || email.isBlank()) {
                throw new UnauthorizedException("Email claim missing from Firebase ID token");
            }

            if (!decoded.isEmailVerified()) {
                throw new UnauthorizedException("Email address in Firebase ID token is not verified");
            }

            return buildClaimsFromFirebaseToken(decoded, rawClaims);
        } catch (UnauthorizedException ue) {
            throw ue;
        } catch (FirebaseAuthException fae) {
            log.warn("Firebase ID token verification failed [{}]: {}", fae.getAuthErrorCode(), fae.getMessage());
            throw new UnauthorizedException("Invalid or expired Firebase ID token");
        } catch (Exception e) {
            log.warn("Firebase ID token verification error: {}", e.getMessage());
            throw new UnauthorizedException("Invalid or expired Firebase ID token");
        }
    }

    private JWTClaimsSet verifyGoogleOAuthToken(String idToken) {
        if (allowedGoogleClientIds.isEmpty() || googleIdTokenVerifier == null) {
            log.warn("Direct Google OAuth ID token rejected because no Google OAuth client IDs are configured");
            throw new UnauthorizedException("Google OAuth client ID is not configured on the server");
        }

        try {
            GoogleIdToken googleIdToken = googleIdTokenVerifier.verify(idToken);
            if (googleIdToken == null) {
                throw new UnauthorizedException("Invalid Google ID token: signature, issuer, audience, or expiry verification failed");
            }

            GoogleIdToken.Payload payload = googleIdToken.getPayload();
            if (payload == null) {
                throw new UnauthorizedException("Google ID token payload is missing");
            }

            if (!GOOGLE_ISSUERS.contains(payload.getIssuer())) {
                throw new UnauthorizedException("Invalid Google token issuer");
            }

            if (payload.getSubject() == null || payload.getSubject().isBlank()) {
                throw new UnauthorizedException("Google ID token subject is missing");
            }

            String email = payload.getEmail();
            if (email == null || email.isBlank()) {
                throw new UnauthorizedException("Email claim missing from Google ID token");
            }

            if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
                throw new UnauthorizedException("Email address in Google ID token is not verified");
            }

            return buildClaimsFromGooglePayload(payload);
        } catch (UnauthorizedException ue) {
            throw ue;
        } catch (Exception e) {
            log.warn("Google OAuth ID token verification failed: {}", e.getMessage());
            throw new UnauthorizedException("Invalid or expired Google ID token");
        }
    }

    private String getExpectedFirebaseIssuer() {
        if (firebaseProjectId.isBlank()) {
            return null;
        }
        return FIREBASE_ISSUER_PREFIX + firebaseProjectId;
    }

    private boolean hasExpectedFirebaseAudience(Object audClaim) {
        if (firebaseProjectId.isBlank() || audClaim == null) {
            return false;
        }
        if (audClaim instanceof String audStr) {
            return firebaseProjectId.equals(audStr);
        }
        if (audClaim instanceof List<?> audList) {
            return audList.stream().anyMatch(item -> firebaseProjectId.equals(String.valueOf(item)));
        }
        return false;
    }

    private static JWTClaimsSet buildClaimsFromFirebaseToken(FirebaseToken decoded, Map<String, Object> rawClaims) {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .subject(decoded.getUid())
                .issuer(decoded.getIssuer())
                .audience(extractAudienceList(rawClaims.get("aud")))
                .claim("email", decoded.getEmail())
                .claim("email_verified", decoded.isEmailVerified());

        if (decoded.getName() != null) {
            builder.claim("name", decoded.getName());
        }
        if (decoded.getPicture() != null) {
            builder.claim("picture", decoded.getPicture());
        }
        Date exp = toDateFromEpochSeconds(rawClaims.get("exp"));
        if (exp != null) {
            builder.expirationTime(exp);
        }
        Date iat = toDateFromEpochSeconds(rawClaims.get("iat"));
        if (iat != null) {
            builder.issueTime(iat);
        }
        if (rawClaims.containsKey("amr")) {
            builder.claim("amr", rawClaims.get("amr"));
        }
        return builder.build();
    }

    private static JWTClaimsSet buildClaimsFromGooglePayload(GoogleIdToken.Payload payload) {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .subject(payload.getSubject())
                .issuer(payload.getIssuer())
                .audience(extractAudienceList(payload.getAudience()))
                .claim("email", payload.getEmail())
                .claim("email_verified", Boolean.TRUE.equals(payload.getEmailVerified()));

        Object name = payload.get("name");
        if (name != null) {
            builder.claim("name", String.valueOf(name));
        }
        Object picture = payload.get("picture");
        if (picture != null) {
            builder.claim("picture", String.valueOf(picture));
        }
        if (payload.getExpirationTimeSeconds() != null) {
            builder.expirationTime(Date.from(Instant.ofEpochSecond(payload.getExpirationTimeSeconds())));
        }
        if (payload.getIssuedAtTimeSeconds() != null) {
            builder.issueTime(Date.from(Instant.ofEpochSecond(payload.getIssuedAtTimeSeconds())));
        }
        return builder.build();
    }

    private static List<String> extractAudienceList(Object aud) {
        if (aud instanceof String audStr && !audStr.isBlank()) {
            return List.of(audStr);
        }
        if (aud instanceof List<?> audList) {
            return audList.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }

    private static Date toDateFromEpochSeconds(Object epochObj) {
        if (epochObj instanceof Number num) {
            return Date.from(Instant.ofEpochSecond(num.longValue()));
        }
        return null;
    }

    static Set<String> parseAllowedClientIds(String commaSeparated, String singleClientId) {
        Set<String> ids = new LinkedHashSet<>();
        addValidClientIds(ids, commaSeparated);
        addValidClientIds(ids, singleClientId);
        return ids;
    }

    private static void addValidClientIds(Set<String> target, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty() && !PLACEHOLDER_CLIENT_ID.equalsIgnoreCase(trimmed)) {
                target.add(trimmed);
            }
        }
    }
}
