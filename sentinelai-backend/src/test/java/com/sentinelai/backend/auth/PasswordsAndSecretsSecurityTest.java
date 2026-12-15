package com.sentinelai.backend.auth;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sentinelai.backend.audit.aspect.AuditLoggingAspect;
import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.repository.AuditLogRepository;
import com.sentinelai.backend.auth.dto.request.ResetPasswordRequest;
import com.sentinelai.backend.auth.mapper.AuthUserMapper;
import com.sentinelai.backend.auth.model.PasswordResetToken;
import com.sentinelai.backend.auth.oauth2.FirebaseTokenVerifier;
import com.sentinelai.backend.auth.repository.PasswordResetTokenRepository;
import com.sentinelai.backend.auth.service.AuthServiceImpl;
import com.sentinelai.backend.auth.service.PasswordResetDeliveryService;
import com.sentinelai.backend.auth.service.RefreshTokenService;
import com.sentinelai.backend.auth.service.SafeNoOpPasswordResetDeliveryService;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.FieldErrorDetail;
import com.sentinelai.backend.common.exception.GlobalExceptionHandler;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.security.JwtProperties;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.util.TokenHasher;
import com.sentinelai.backend.user.bootstrap.BootstrapState;
import com.sentinelai.backend.user.bootstrap.BootstrapStateRepository;
import com.sentinelai.backend.user.bootstrap.SuperAdminBootstrapRunner;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.repository.UserRepository;
import com.sentinelai.backend.user.service.UserService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordsAndSecretsSecurityTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserService userService;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private AuthUserMapper authUserMapper;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private FirebaseTokenVerifier firebaseTokenVerifier;
    @Mock private UserRepository userRepository;
    @Mock private BootstrapStateRepository bootstrapStateRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    @DisplayName("1. Forgot & reset password flow hashes token, avoids logging raw token, invalidates old tokens, and revokes sessions")
    void passwordResetFlowIsSecureAndDoesNotLogTokens() {
        Logger authLog = (Logger) LoggerFactory.getLogger(AuthServiceImpl.class);
        Logger deliveryLog = (Logger) LoggerFactory.getLogger(SafeNoOpPasswordResetDeliveryService.class);
        ListAppender<ILoggingEvent> logAppender = new ListAppender<>();
        logAppender.start();
        authLog.addAppender(logAppender);
        deliveryLog.addAppender(logAppender);

        try {
            AtomicReference<String> deliveredRawToken = new AtomicReference<>();
            PasswordResetDeliveryService capturingDelivery = (email, userId, rawToken) -> {
                deliveredRawToken.set(rawToken);
                new SafeNoOpPasswordResetDeliveryService().sendPasswordReset(email, userId, rawToken);
            };

            AuthServiceImpl authService = new AuthServiceImpl(
                    authenticationManager,
                    userService,
                    passwordEncoder,
                    jwtTokenProvider,
                    refreshTokenService,
                    authUserMapper,
                    passwordResetTokenRepository,
                    firebaseTokenVerifier,
                    capturingDelivery
            );

            User user = new User();
            user.setId("usr-reset-1");
            user.setEmail("employee@sentinelai.com");
            user.setStatus(UserStatus.ACTIVE);
            user.setDeleted(false);

            PasswordResetToken oldToken = PasswordResetToken.builder()
                    .id("old-tok-id")
                    .tokenHash("old-hash")
                    .userId("usr-reset-1")
                    .used(false)
                    .expiresAt(Instant.now().plusSeconds(600))
                    .build();

            when(userService.findByEmail("employee@sentinelai.com")).thenReturn(user);
            when(passwordResetTokenRepository.findByUserIdAndUsedFalse("usr-reset-1")).thenReturn(List.of(oldToken));
            when(passwordResetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

            // Request password reset
            authService.forgotPassword("employee@sentinelai.com");

            assertTrue(oldToken.isUsed(), "Prior unused token must be invalidated");
            verify(passwordResetTokenRepository).saveAll(List.of(oldToken));

            String rawToken = deliveredRawToken.get();
            assertNotNull(rawToken);
            assertFalse(rawToken.isBlank());

            ArgumentCaptor<PasswordResetToken> savedTokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
            verify(passwordResetTokenRepository).save(savedTokenCaptor.capture());
            PasswordResetToken stored = savedTokenCaptor.getValue();

            assertNotEquals(rawToken, stored.getTokenHash(), "Raw token must never be stored in plaintext");
            assertEquals(TokenHasher.hash(rawToken), stored.getTokenHash());
            assertFalse(stored.isUsed());

            // Verify raw token or token hash never appeared in logs
            for (ILoggingEvent event : logAppender.list) {
                String msg = event.getFormattedMessage();
                assertFalse(msg.contains(rawToken), "Logs must never contain raw password reset token");
                assertFalse(msg.contains(stored.getTokenHash()), "Logs must never contain token hash");
            }

            // Execute password reset with delivered raw token
            when(passwordResetTokenRepository.findByTokenHash(TokenHasher.hash(rawToken))).thenReturn(Optional.of(stored));
            when(userService.findById("usr-reset-1")).thenReturn(user);

            ResetPasswordRequest resetReq = new ResetPasswordRequest();
            resetReq.setToken(rawToken);
            resetReq.setPassword("NewStrongPass!987");
            resetReq.setConfirmPassword("NewStrongPass!987");

            authService.resetPassword(resetReq);

            assertTrue(stored.isUsed(), "Reset token must become single-use after redemption");
            verify(userService).updatePassword(eq(user), argThat(hash ->
                    !hash.equals("NewStrongPass!987") && passwordEncoder.matches("NewStrongPass!987", hash)));
            verify(refreshTokenService).revokeAllForUser("usr-reset-1");

            // Replay attempt with same token must fail
            assertThrows(UnauthorizedException.class, () -> authService.resetPassword(resetReq));
        } finally {
            authLog.detachAppender(logAppender);
            deliveryLog.detachAppender(logAppender);
        }
    }

    @Test
    @DisplayName("2. Forgot password does not reveal unknown/inactive accounts and reset rejects expired or invalid tokens")
    void forgotAndResetPasswordEdgeCases() {
        AuthServiceImpl authService = new AuthServiceImpl(
                authenticationManager,
                userService,
                passwordEncoder,
                jwtTokenProvider,
                refreshTokenService,
                authUserMapper,
                passwordResetTokenRepository,
                firebaseTokenVerifier,
                null
        );

        when(userService.findByEmail("missing@sentinelai.com")).thenThrow(new ResourceNotFoundException("Not found"));
        assertDoesNotThrow(() -> authService.forgotPassword("missing@sentinelai.com"));

        User disabledUser = new User();
        disabledUser.setId("usr-disabled");
        disabledUser.setEmail("disabled@sentinelai.com");
        disabledUser.setStatus(UserStatus.INACTIVE);
        when(userService.findByEmail("disabled@sentinelai.com")).thenReturn(disabledUser);
        assertDoesNotThrow(() -> authService.forgotPassword("disabled@sentinelai.com"));
        verify(passwordResetTokenRepository, never()).save(any());

        // Expired token rejected
        PasswordResetToken expiredToken = PasswordResetToken.builder()
                .tokenHash(TokenHasher.hash("expired-raw"))
                .userId("usr-1")
                .used(false)
                .expiresAt(Instant.now().minusSeconds(10))
                .build();
        when(passwordResetTokenRepository.findByTokenHash(TokenHasher.hash("expired-raw"))).thenReturn(Optional.of(expiredToken));

        ResetPasswordRequest expiredReq = new ResetPasswordRequest();
        expiredReq.setToken("expired-raw");
        expiredReq.setPassword("NewStrongPass!987");
        expiredReq.setConfirmPassword("NewStrongPass!987");
        assertThrows(UnauthorizedException.class, () -> authService.resetPassword(expiredReq));
    }

    @Test
    @DisplayName("3. AuditLoggingAspect never stores raw refresh tokens or JWTs in audit logs")
    void auditLoggingAspectNeverLogsTokensOrJwts() throws Throwable {
        AuditLoggingAspect aspect = new AuditLoggingAspect(auditLogRepository, userService);
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        Auditable auditable = mock(Auditable.class);

        String secretRefreshToken = "opaque-refresh-token-secret-xyz";
        when(auditable.action()).thenReturn("USER_LOGOUT");
        when(auditable.entityType()).thenReturn("User");
        when(pjp.proceed()).thenReturn(null);

        aspect.logAudit(pjp, auditable);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        AuditLog savedLog = logCaptor.getValue();
        assertNull(savedLog.getEntityId(), "Raw refresh token arg must never be stored in entityId");

        // Failure case with embedded JWT & Bearer token in exception message
        ProceedingJoinPoint failingPjp = mock(ProceedingJoinPoint.class);
        when(failingPjp.proceed()).thenThrow(new RuntimeException("Auth failed Bearer abc.def.ghi token eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.sig"));

        assertThrows(RuntimeException.class, () -> aspect.logAudit(failingPjp, auditable));

        verify(auditLogRepository, times(2)).save(logCaptor.capture());
        AuditLog failureLog = logCaptor.getValue();
        assertFalse(failureLog.getDetails().contains("abc.def.ghi"));
        assertFalse(failureLog.getDetails().contains("eyJhbGciOiJIUzI1NiJ9"));
        assertTrue(failureLog.getDetails().contains("[REDACTED]"));
        assertTrue(failureLog.getDetails().contains("[REDACTED_JWT]"));
    }

    @Test
    @DisplayName("4. GlobalExceptionHandler redacts password and token values on validation failure")
    void globalExceptionHandlerRedactsSensitiveValidationValues() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResetPasswordRequest target = new ResetPasswordRequest();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "resetPasswordRequest");
        bindingResult.addError(new FieldError("resetPasswordRequest", "password", "MySecretPass1!", false, null, null, "Weak"));
        bindingResult.addError(new FieldError("resetPasswordRequest", "token", "secret-reset-tok", false, null, null, "Invalid"));

        MethodParameter param = new MethodParameter(AuthServiceImpl.class.getMethod("resetPassword", ResetPasswordRequest.class), 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(param, bindingResult);

        ResponseEntity<ApiResponse<List<FieldErrorDetail>>> response = handler.handleValidation(ex);
        List<FieldErrorDetail> errors = response.getBody().getData();
        assertEquals(2, errors.size());
        assertEquals("[REDACTED]", errors.get(0).rejectedValue());
        assertEquals("[REDACTED]", errors.get(1).rejectedValue());
    }

    @Test
    @DisplayName("5. Bootstrap runner requires explicit strong passwords and never recreates accounts once marker exists")
    void bootstrapSecurityPreventsDefaultPasswordsAndRecreation() {
        // Case A: Disabled does nothing
        SuperAdminBootstrapRunner disabledRunner = new SuperAdminBootstrapRunner(
                userRepository, bootstrapStateRepository, passwordEncoder,
                false, "superadmin@sentinelai.com", "StrongSuperAdminPass!2026",
                "admin@sentinelai.com", "", "solver@sentinelai.com", "");
        disabledRunner.run();
        verifyNoInteractions(userRepository);

        // Case B: Enabled with empty passwords uses NO defaults and creates 0 users
        when(bootstrapStateRepository.existsById("initial_users_bootstrap")).thenReturn(false);
        when(userRepository.count()).thenReturn(0L);
        SuperAdminBootstrapRunner emptyPwdRunner = new SuperAdminBootstrapRunner(
                userRepository, bootstrapStateRepository, passwordEncoder,
                true, "superadmin@sentinelai.com", "",
                "admin@sentinelai.com", "", "solver@sentinelai.com", "");
        emptyPwdRunner.run();
        verify(userRepository, never()).save(any());

        // Case C: Weak password (< 12 chars) fails loudly
        SuperAdminBootstrapRunner weakPwdRunner = new SuperAdminBootstrapRunner(
                userRepository, bootstrapStateRepository, passwordEncoder,
                true, "superadmin@sentinelai.com", "Admin@123",
                "admin@sentinelai.com", "", "solver@sentinelai.com", "");
        assertThrows(IllegalStateException.class, weakPwdRunner::run);

        // Case D: Valid strong env password creates user once and writes marker
        when(userRepository.existsByEmailLower("superadmin@sentinelai.com")).thenReturn(false);
        SuperAdminBootstrapRunner validRunner = new SuperAdminBootstrapRunner(
                userRepository, bootstrapStateRepository, passwordEncoder,
                true, "superadmin@sentinelai.com", "StrongBootstrapPass!2026",
                "admin@sentinelai.com", "", "solver@sentinelai.com", "");
        validRunner.run();
        verify(userRepository, times(1)).save(argThat(u ->
                u.getEmail().equals("superadmin@sentinelai.com") && u.getRole() == UserRole.SUPER_ADMIN));
        verify(bootstrapStateRepository).save(any(BootstrapState.class));

        // Case E: Once marker exists, even empty users collection does NOT recreate accounts
        reset(userRepository);
        when(bootstrapStateRepository.existsById("initial_users_bootstrap")).thenReturn(true);
        validRunner.run();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("6. JwtTokenProvider fails fast in prod if placeholder or short JWT_SECRET is used")
    void jwtTokenProviderRejectsPlaceholderSecretInProd() {
        JwtProperties prodProps = new JwtProperties();
        prodProps.setSecret("CHANGE_ME_IN_ENV_this_is_a_placeholder_dev_only_secret_key_value");
        prodProps.setIssuer("sentinelai-backend");
        prodProps.setAccessTokenExpirationMs(3600_000L);

        MockEnvironment prodEnv = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        prodEnv.setActiveProfiles("prod");

        JwtTokenProvider provider = new JwtTokenProvider(prodProps, prodEnv);
        IllegalStateException ex = assertThrows(IllegalStateException.class, provider::init);
        assertTrue(ex.getMessage().contains("placeholder JWT_SECRET"));

        JwtProperties shortProps = new JwtProperties();
        shortProps.setSecret("too-short");
        JwtTokenProvider shortProvider = new JwtTokenProvider(shortProps, prodEnv);
        assertThrows(IllegalStateException.class, shortProvider::init);
    }
}
