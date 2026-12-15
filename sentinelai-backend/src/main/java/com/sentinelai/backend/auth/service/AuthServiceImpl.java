package com.sentinelai.backend.auth.service;

import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.dto.request.ResetPasswordRequest;
import com.sentinelai.backend.auth.dto.request.UpdateProfileRequest;
import com.sentinelai.backend.auth.dto.response.AuthResponseDto;
import com.sentinelai.backend.auth.dto.response.AuthUserDto;
import com.sentinelai.backend.auth.dto.response.RefreshTokenResponseDto;
import com.sentinelai.backend.auth.mapper.AuthUserMapper;
import com.sentinelai.backend.auth.model.PasswordResetToken;
import com.sentinelai.backend.auth.model.RefreshToken;
import com.sentinelai.backend.auth.oauth2.FirebaseTokenVerifier;
import com.sentinelai.backend.auth.repository.PasswordResetTokenRepository;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.auth.dto.request.FirebaseLoginRequest;
import java.util.List;
import com.nimbusds.jwt.JWTClaimsSet;
import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.common.util.TokenHasher;
import com.sentinelai.backend.user.model.MfaMethod;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.lang.Nullable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuthUserMapper authUserMapper;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final FirebaseTokenVerifier firebaseTokenVerifier;
    private final PasswordResetDeliveryService passwordResetDeliveryService;

    @Value("${app.security.password-reset.token-expiration-ms:1800000}") // 30 minutes
    private long passwordResetTokenExpirationMs = 1_800_000L;

    @Value("${employee.google.self-registration.enabled:true}")
    private boolean selfRegistrationEnabled = true;

    @Value("${employee.google.allowed-domains:}")
    private String allowedDomains = "";

    @Autowired
    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            AuthUserMapper authUserMapper,
            PasswordResetTokenRepository passwordResetTokenRepository,
            FirebaseTokenVerifier firebaseTokenVerifier,
            @Nullable PasswordResetDeliveryService passwordResetDeliveryService) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.authUserMapper = authUserMapper;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.firebaseTokenVerifier = firebaseTokenVerifier;
        this.passwordResetDeliveryService = passwordResetDeliveryService != null
                ? passwordResetDeliveryService
                : new SafeNoOpPasswordResetDeliveryService();
    }

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            AuthUserMapper authUserMapper,
            PasswordResetTokenRepository passwordResetTokenRepository,
            FirebaseTokenVerifier firebaseTokenVerifier) {
        this(
                authenticationManager,
                userService,
                passwordEncoder,
                jwtTokenProvider,
                refreshTokenService,
                authUserMapper,
                passwordResetTokenRepository,
                firebaseTokenVerifier,
                new SafeNoOpPasswordResetDeliveryService()
        );
    }

    public void setSelfRegistrationEnabled(boolean selfRegistrationEnabled) {
        this.selfRegistrationEnabled = selfRegistrationEnabled;
    }

    public void setAllowedDomains(String allowedDomains) {
        this.allowedDomains = allowedDomains;
    }

    @Override
    @com.sentinelai.backend.common.annotation.Auditable(action = "USER_LOGIN", entityType = "User")
    public AuthResponseDto login(LoginRequest request) {
        User user = authenticateAndValidateActive(request.getEmail(), request.getPassword());

        if (request.getPortal() != null && !request.getPortal().isBlank()) {
            UserRole requiredRole = resolvePortalRole(request.getPortal());
            enforcePortalRole(user, requiredRole);
        }

        userService.recordSuccessfulLogin(user);
        return issueTokens(user);
    }

    @Override
    @com.sentinelai.backend.common.annotation.Auditable(action = "EMPLOYEE_LOGIN", entityType = "User")
    public AuthResponseDto loginEmployee(LoginRequest request) {
        User user = authenticateAndValidateActive(request.getEmail(), request.getPassword());
        enforcePortalRole(user, UserRole.EMPLOYEE);

        userService.recordSuccessfulLogin(user);
        return issueTokens(user);
    }

    @Override
    @com.sentinelai.backend.common.annotation.Auditable(action = "SOLVER_LOGIN", entityType = "User")
    public AuthResponseDto loginSolver(LoginRequest request) {
        User user = authenticateAndValidateActive(request.getEmail(), request.getPassword());
        enforcePortalRole(user, UserRole.ISSUE_SOLVER);

        userService.recordSuccessfulLogin(user);
        return issueTokens(user);
    }

    private User authenticateAndValidateActive(String email, String password) {
        User user = authenticate(email, password);

        if (user.getStatus() != UserStatus.ACTIVE || user.isDeleted()) {
            throw new UnauthorizedException("Account is inactive or disabled. Please contact your administrator.");
        }

        if (userService.isLocked(user, Instant.now())) {
            throw new UnauthorizedException("Account is locked. Please try again later or reset your password.");
        }

        return user;
    }

    private UserRole resolvePortalRole(String portal) {
        String normalized = portal.trim().toLowerCase();
        if ("employee".equals(normalized)) {
            return UserRole.EMPLOYEE;
        }
        if ("issue_solver".equals(normalized) || "solver".equals(normalized)) {
            return UserRole.ISSUE_SOLVER;
        }
        throw new ForbiddenException("Access denied: Unsupported login portal.");
    }

    private void enforcePortalRole(User user, UserRole requiredRole) {
        if (user.getRole() != requiredRole) {
            log.warn("Portal login rejected for user {}: role {} does not match required portal role {}",
                    user.getId(), user.getRole(), requiredRole);
            if (requiredRole == UserRole.EMPLOYEE) {
                throw new ForbiddenException("Access denied: Only authorized Employee accounts can sign in through the Employee login flow.");
            }
            throw new ForbiddenException("Access denied: Only authorized Issue Solver accounts can sign in through the Issue Solver login flow.");
        }
    }

    @Override
    @com.sentinelai.backend.common.annotation.Auditable(action = "USER_LOGIN_FIREBASE", entityType = "User")
    public AuthResponseDto loginWithFirebase(FirebaseLoginRequest request) {
        if (request == null || request.getIdToken() == null || request.getIdToken().isBlank()) {
            log.warn("Google authentication rejected: ID token is missing or empty");
            throw new UnauthorizedException("ID token is required");
        }

        log.info("Processing Google/Firebase authentication request");
        JWTClaimsSet claimsSet = firebaseTokenVerifier.verifyIdToken(request.getIdToken());
        String email = null;
        try {
            email = claimsSet.getStringClaim("email");
        } catch (Exception e) {
            log.warn("Email claim missing from Google ID token: {}", e.getMessage());
            throw new UnauthorizedException("Email claim missing from Google ID token");
        }

        if (email == null || email.isBlank()) {
            log.warn("Email claim is empty in Google ID token");
            throw new UnauthorizedException("Email claim missing from Google ID token");
        }

        Boolean emailVerified;
        try {
            emailVerified = claimsSet.getBooleanClaim("email_verified");
        } catch (Exception e) {
            log.warn("Invalid email_verified claim in Google/Firebase ID token: {}", e.getMessage());
            throw new UnauthorizedException("Email address in ID token is not verified");
        }
        if (!Boolean.TRUE.equals(emailVerified)) {
            log.warn("Google/Firebase login rejected: email {} is not verified", email);
            throw new UnauthorizedException("Email address in ID token is not verified");
        }

        String normalizedEmail = email.trim().toLowerCase();

        User user;
        try {
            user = userService.findByEmail(normalizedEmail);
        } catch (ResourceNotFoundException e) {
            user = null;
        }

        if (user != null) {
            // Existing user branch
            if (user.getRole() != UserRole.EMPLOYEE) {
                log.warn("Google login rejected: Account with email {} already exists with different role {}",
                        normalizedEmail, user.getRole());
                throw new UnauthorizedException("An account with this email already exists with a different role.");
            }

            if (user.getStatus() != UserStatus.ACTIVE || user.isDeleted()) {
                log.warn("Google login rejected: Employee account {} is inactive or disabled", normalizedEmail);
                throw new UnauthorizedException("Employee account is inactive or disabled. Please contact your administrator.");
            }

            if (userService.isLocked(user, Instant.now())) {
                log.warn("Google login rejected: Employee account {} is locked", normalizedEmail);
                throw new UnauthorizedException("Account is locked. Please try again later or contact your administrator.");
            }

            if (user.getProvider() != AuthProvider.GOOGLE) {
                user.setProvider(AuthProvider.GOOGLE);
            }
            if (user.getProviderId() == null) {
                user.setProviderId(claimsSet.getSubject());
            }
            user = userService.save(user);
            log.info("Existing active Employee {} successfully logged in via Google", normalizedEmail);
        } else {
            // Self-registration branch
            if (!selfRegistrationEnabled) {
                log.warn("Google Employee self-registration is disabled. Rejecting unknown account: {}", normalizedEmail);
                throw new UnauthorizedException("Google Employee self-registration is currently disabled.");
            }

            if (allowedDomains != null && !allowedDomains.isBlank()) {
                String domain = normalizedEmail.substring(normalizedEmail.indexOf("@") + 1);
                List<String> allowedList = Arrays.stream(allowedDomains.split(","))
                        .map(String::trim)
                        .map(String::toLowerCase)
                        .filter(d -> !d.isEmpty())
                        .toList();
                if (!allowedList.isEmpty() && !allowedList.contains(domain)) {
                    log.warn("Google account domain {} is not in allowed domains list: {}", domain, allowedDomains);
                    throw new UnauthorizedException("Google account domain is not authorized for Employee registration.");
                }
            }

            String name = null;
            try {
                name = claimsSet.getStringClaim("name");
            } catch (Exception ignored) {
            }
            if (name == null || name.isBlank()) {
                int atIdx = normalizedEmail.indexOf("@");
                String localPart = atIdx > 0 ? normalizedEmail.substring(0, atIdx) : normalizedEmail;
                name = localPart.substring(0, 1).toUpperCase() + localPart.substring(1);
            }

            user = new User();
            user.setEmail(normalizedEmail);
            user.setName(name);
            user.setRole(UserRole.EMPLOYEE);
            user.setStatus(UserStatus.ACTIVE);
            user.setProvider(AuthProvider.GOOGLE);
            user.setProviderId(claimsSet.getSubject());
            user.setPasswordHash(null);
            user.setDepartment(null);
            user.setPermissions(RoleDefaults.forRole(UserRole.EMPLOYEE));
            user.setCreatedAt(Instant.now());
            user.setUpdatedAt(Instant.now());

            try {
                user = userService.save(user);
                log.info("Successfully created new Employee record via Google self-registration: {}", normalizedEmail);
            } catch (DuplicateKeyException ex) {
                log.warn("Concurrent self-registration for {}. Reloading persisted user.", normalizedEmail);
                user = userService.findByEmail(normalizedEmail);
                if (user.getRole() != UserRole.EMPLOYEE) {
                    throw new UnauthorizedException("An account with this email already exists with a different role.");
                }
            }
        }

        try {
            List<String> amr = claimsSet.getStringListClaim("amr");
            boolean hasMfa = amr != null && amr.contains("mfa");
            if (user.isMfaEnabled() != hasMfa) {
                user.setMfaEnabled(hasMfa);
                user = userService.save(user);
            }
        } catch (Exception e) {
            log.warn("Failed to fetch amr claim for MFA sync: {}", e.getMessage());
        }

        userService.recordSuccessfulLogin(user);
        return issueTokens(user);
    }


    @Override
    public RefreshTokenResponseDto refreshAccessToken(String rawRefreshToken) {
        RefreshToken refreshToken = refreshTokenService.validate(rawRefreshToken);
        User user = userService.findById(refreshToken.getUserId());

        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        String accessToken = jwtTokenProvider.generateAccessToken(principal);

        return RefreshTokenResponseDto.builder()
                .accessToken(accessToken)
                .expiresAt(jwtTokenProvider.getAccessTokenExpiry().toString())
                .build();
    }

    @Override
    @com.sentinelai.backend.common.annotation.Auditable(action = "USER_LOGOUT", entityType = "User")
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    @Override
    public void forgotPassword(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        User user;
        try {
            user = userService.findByEmail(email.trim());
        } catch (ResourceNotFoundException ex) {
            // Deliberately swallowed: the caller always sees the same generic
            // success response, regardless of whether the email is registered.
            log.debug("Password reset requested for unknown email");
            return;
        }

        if (user.getStatus() != UserStatus.ACTIVE || user.isDeleted()) {
            log.debug("Password reset skipped for inactive/deleted user {}", user.getId());
            return;
        }

        // Invalidate any previously issued unused reset tokens so only the latest token is valid.
        List<PasswordResetToken> priorTokens = passwordResetTokenRepository.findByUserIdAndUsedFalse(user.getId());
        if (priorTokens != null && !priorTokens.isEmpty()) {
            priorTokens.forEach(t -> t.setUsed(true));
            passwordResetTokenRepository.saveAll(priorTokens);
        }

        String rawToken = TokenHasher.generateToken();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .tokenHash(TokenHasher.hash(rawToken))
                .userId(user.getId())
                .expiresAt(Instant.now().plusMillis(passwordResetTokenExpirationMs))
                .used(false)
                .createdAt(Instant.now())
                .build();
        passwordResetTokenRepository.save(resetToken);

        // Deliver out of band without ever logging the raw reset token.
        passwordResetDeliveryService.sendPasswordReset(user.getEmail(), user.getId(), rawToken);
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        if (request == null || request.getToken() == null || request.getToken().isBlank()) {
            throw new UnauthorizedException("Invalid or expired reset token");
        }
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(TokenHasher.hash(request.getToken()))
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired reset token"));

        if (!resetToken.isUsable(Instant.now())) {
            throw new UnauthorizedException("Invalid or expired reset token");
        }

        User user = userService.findById(resetToken.getUserId());
        if (user.getStatus() != UserStatus.ACTIVE || user.isDeleted()) {
            throw new UnauthorizedException("Account is inactive or disabled. Please contact your administrator.");
        }

        userService.updatePassword(user, passwordEncoder.encode(request.getPassword()));

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // Reasonable security default: a password reset invalidates every
        // existing session, not just the one that requested it.
        refreshTokenService.revokeAllForUser(user.getId());
    }

    @Override
    public User updateProfile(String userId, UpdateProfileRequest request) {
        User user = userService.findById(userId);
        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName().trim());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar().trim());
        }
        return userService.save(user);
    }

    // --- helpers ---

    private User authenticate(String email, String password) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        } catch (LockedException | DisabledException ex) {
            throw new UnauthorizedException("Account is locked. Please try again later or reset your password.");
        } catch (BadCredentialsException ex) {
            User user = findUserForFailureTracking(email);
            if (user != null) {
                userService.recordFailedLogin(user);
            }
            throw ex; // handled by GlobalExceptionHandler -> 401 "Invalid credentials"
        }
        return userService.findByEmail(email);
    }

    private User findUserForFailureTracking(String email) {
        try {
            return userService.findByEmail(email);
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private AuthResponseDto issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        String accessToken = jwtTokenProvider.generateAccessToken(principal);
        String refreshToken = refreshTokenService.issue(user.getId());
        AuthUserDto userDto = authUserMapper.toAuthUserDto(user);

        return AuthResponseDto.builder()
                .user(userDto)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresAt(jwtTokenProvider.getAccessTokenExpiry().toString())
                .requiresMfa(false)
                .build();
    }
}
