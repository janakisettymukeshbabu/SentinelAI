package com.sentinelai.backend.auth;

import com.nimbusds.jwt.JWTClaimsSet;
import com.sentinelai.backend.auth.dto.request.FirebaseLoginRequest;
import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.dto.response.AuthResponseDto;
import com.sentinelai.backend.auth.dto.response.AuthUserDto;
import com.sentinelai.backend.auth.mapper.AuthUserMapper;
import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.auth.oauth2.FirebaseTokenVerifier;
import com.sentinelai.backend.auth.repository.PasswordResetTokenRepository;
import com.sentinelai.backend.auth.service.AuthServiceImpl;
import com.sentinelai.backend.auth.service.RefreshTokenService;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceRoleTest {

    @Mock
    private UserService userService;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private AuthUserMapper authUserMapper;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private FirebaseTokenVerifier firebaseTokenVerifier;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(
                authenticationManager,
                userService,
                passwordEncoder,
                jwtTokenProvider,
                refreshTokenService,
                authUserMapper,
                passwordResetTokenRepository,
                firebaseTokenVerifier
        );
        authService.setSelfRegistrationEnabled(true);
        authService.setAllowedDomains("");
    }

    @Test
    @DisplayName("Test 1: Existing ACTIVE Employee Google login succeeds")
    void test1_existingActiveEmployeeGoogleLoginSucceeds() {
        User employee = new User();
        employee.setId("emp-mongo-id-1");
        employee.setEmail("active.emp@google.com");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.ACTIVE);
        employee.setProvider(AuthProvider.GOOGLE);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "active.emp@google.com")
                .subject("google-sub-1")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token1")).thenReturn(claims);
        when(userService.findByEmail("active.emp@google.com")).thenReturn(employee);
        when(userService.save(any(User.class))).thenReturn(employee);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-token-1");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("emp-mongo-id-1")).thenReturn("refresh-token-1");
        when(authUserMapper.toAuthUserDto(employee)).thenReturn(AuthUserDto.builder().email("active.emp@google.com").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token1");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        assertEquals("jwt-token-1", response.getAccessToken());
        assertEquals("refresh-token-1", response.getRefreshToken());
        assertEquals("employee", response.getUser().getRole());
        verify(userService).recordSuccessfulLogin(employee);
    }

    @Test
    @DisplayName("Test 2: First-time verified Google user automatically creates Employee")
    void test2_firstTimeGoogleUserAutomaticallyCreatesEmployee() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "new.employee@google.com")
                .claim("name", "Jane Doe")
                .subject("google-uid-new")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-new")).thenReturn(claims);
        when(userService.findByEmail("new.employee@google.com")).thenThrow(new ResourceNotFoundException("User not found"));

        User createdUser = new User();
        createdUser.setId("created-id-2");
        createdUser.setEmail("new.employee@google.com");
        createdUser.setName("Jane Doe");
        createdUser.setRole(UserRole.EMPLOYEE);
        createdUser.setStatus(UserStatus.ACTIVE);
        createdUser.setProvider(AuthProvider.GOOGLE);
        createdUser.setProviderId("google-uid-new");

        when(userService.save(any(User.class))).thenReturn(createdUser);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-token-new");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("created-id-2")).thenReturn("refresh-token-new");
        when(authUserMapper.toAuthUserDto(any(User.class))).thenReturn(AuthUserDto.builder().email("new.employee@google.com").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-new");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService, atLeastOnce()).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("new.employee@google.com", saved.getEmail());
        assertEquals("Jane Doe", saved.getName());
        assertEquals(UserRole.EMPLOYEE, saved.getRole());
        assertEquals(UserStatus.ACTIVE, saved.getStatus());
        assertEquals(AuthProvider.GOOGLE, saved.getProvider());
        assertEquals("google-uid-new", saved.getProviderId());
        assertNull(saved.getPasswordHash());
    }

    @Test
    @DisplayName("Test 3: First-time Google user receives SentinelAI JWT after automatic creation")
    void test3_firstTimeGoogleUserReceivesSentinelAiJwt() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "fresh.user@google.com")
                .claim("name", "Fresh User")
                .subject("google-uid-fresh")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-fresh")).thenReturn(claims);
        when(userService.findByEmail("fresh.user@google.com")).thenThrow(new ResourceNotFoundException("User not found"));

        User createdUser = new User();
        createdUser.setId("fresh-id");
        createdUser.setEmail("fresh.user@google.com");
        createdUser.setRole(UserRole.EMPLOYEE);
        createdUser.setStatus(UserStatus.ACTIVE);

        when(userService.save(any(User.class))).thenReturn(createdUser);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("sentinelai.jwt.access");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("fresh-id")).thenReturn("sentinelai.jwt.refresh");
        when(authUserMapper.toAuthUserDto(any(User.class))).thenReturn(AuthUserDto.builder().id("fresh-id").email("fresh.user@google.com").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-fresh");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        assertEquals("sentinelai.jwt.access", response.getAccessToken());
        assertEquals("sentinelai.jwt.refresh", response.getRefreshToken());
        assertEquals("employee", response.getUser().getRole());
        assertEquals("fresh-id", response.getUser().getId());
    }

    @Test
    @DisplayName("Test 4: Second login with same Google email does NOT create duplicate user")
    void test4_secondLoginDoesNotCreateDuplicateUser() {
        User existingUser = new User();
        existingUser.setId("existing-user-id");
        existingUser.setEmail("repeat.user@google.com");
        existingUser.setRole(UserRole.EMPLOYEE);
        existingUser.setStatus(UserStatus.ACTIVE);
        existingUser.setProvider(AuthProvider.GOOGLE);
        existingUser.setProviderId("google-uid-repeat");

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "repeat.user@google.com")
                .subject("google-uid-repeat")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-repeat")).thenReturn(claims);
        when(userService.findByEmail("repeat.user@google.com")).thenReturn(existingUser);
        when(userService.save(any(User.class))).thenReturn(existingUser);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-repeat");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("existing-user-id")).thenReturn("refresh-repeat");
        when(authUserMapper.toAuthUserDto(existingUser)).thenReturn(AuthUserDto.builder().id("existing-user-id").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-repeat");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        assertEquals("existing-user-id", response.getUser().getId());
        verify(userService).recordSuccessfulLogin(existingUser);
    }

    @Test
    @DisplayName("Test 5: Existing ADMIN Google identity is NOT converted to EMPLOYEE")
    void test5_existingAdminIsNotConvertedToEmployee() {
        User admin = new User();
        admin.setEmail("admin@sentinelai.com");
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "admin@sentinelai.com")
                .subject("google-sub-admin")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-admin")).thenReturn(claims);
        when(userService.findByEmail("admin@sentinelai.com")).thenReturn(admin);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-admin");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("An account with this email already exists with a different role.", ex.getMessage());
        assertEquals(UserRole.ADMIN, admin.getRole());
    }

    @Test
    @DisplayName("Test 6: Existing SUPER_ADMIN Google identity is NOT converted to EMPLOYEE")
    void test6_existingSuperAdminIsNotConvertedToEmployee() {
        User superAdmin = new User();
        superAdmin.setEmail("superadmin@sentinelai.com");
        superAdmin.setRole(UserRole.SUPER_ADMIN);
        superAdmin.setStatus(UserStatus.ACTIVE);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "superadmin@sentinelai.com")
                .subject("google-sub-superadmin")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-superadmin")).thenReturn(claims);
        when(userService.findByEmail("superadmin@sentinelai.com")).thenReturn(superAdmin);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-superadmin");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("An account with this email already exists with a different role.", ex.getMessage());
        assertEquals(UserRole.SUPER_ADMIN, superAdmin.getRole());
    }

    @Test
    @DisplayName("Test 7: Existing ISSUE_SOLVER Google identity is NOT converted to EMPLOYEE")
    void test7_existingIssueSolverIsNotConvertedToEmployee() {
        User solver = new User();
        solver.setEmail("solver@sentinelai.com");
        solver.setRole(UserRole.ISSUE_SOLVER);
        solver.setStatus(UserStatus.ACTIVE);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "solver@sentinelai.com")
                .subject("google-sub-solver")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-solver")).thenReturn(claims);
        when(userService.findByEmail("solver@sentinelai.com")).thenReturn(solver);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-solver");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("An account with this email already exists with a different role.", ex.getMessage());
        assertEquals(UserRole.ISSUE_SOLVER, solver.getRole());
    }

    @Test
    @DisplayName("Test 8: Inactive existing Employee is rejected")
    void test8_inactiveExistingEmployeeIsRejected() {
        User employee = new User();
        employee.setEmail("inactive.emp@google.com");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.INACTIVE);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "inactive.emp@google.com")
                .subject("google-sub-inactive")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-inactive")).thenReturn(claims);
        when(userService.findByEmail("inactive.emp@google.com")).thenReturn(employee);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-inactive");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertTrue(ex.getMessage().contains("Employee account is inactive or disabled"));
    }

    @Test
    @DisplayName("Test 9: Invalid Firebase token is rejected")
    void test9_invalidFirebaseTokenIsRejected() {
        when(firebaseTokenVerifier.verifyIdToken("invalid-token"))
                .thenThrow(new UnauthorizedException("Invalid Google/Firebase ID token: Signature verification failed"));

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("invalid-token");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertTrue(ex.getMessage().contains("Invalid Google/Firebase ID token"));
    }

    @Test
    @DisplayName("Test 10: Missing Firebase token is rejected")
    void test10_missingFirebaseTokenIsRejected() {
        FirebaseLoginRequest emptyReq = new FirebaseLoginRequest();
        emptyReq.setIdToken("");

        UnauthorizedException ex1 = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(emptyReq));
        assertEquals("ID token is required", ex1.getMessage());

        UnauthorizedException ex2 = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(null));
        assertEquals("ID token is required", ex2.getMessage());
    }

    @Test
    @DisplayName("Test 11: Inactive Employee password login fails with UnauthorizedException")
    void test11_inactiveEmployeePasswordLoginFails() {
        User employee = new User();
        employee.setEmail("emp@sentinelai.com");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.INACTIVE);

        when(authenticationManager.authenticate(any())).thenReturn(null);
        when(userService.findByEmail("emp@sentinelai.com")).thenReturn(employee);

        LoginRequest request = new LoginRequest();
        request.setEmail("emp@sentinelai.com");
        request.setPassword("Password123!");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.login(request));
        assertEquals("Account is inactive or disabled. Please contact your administrator.", ex.getMessage());
    }

    @Test
    @DisplayName("Test 12: Admin-created Employee can still login with Google")
    void test12_adminCreatedEmployeeCanLoginWithGoogle() {
        User adminCreatedEmp = new User();
        adminCreatedEmp.setId("admin-created-emp-id");
        adminCreatedEmp.setEmail("admincreated.emp@company.com");
        adminCreatedEmp.setRole(UserRole.EMPLOYEE);
        adminCreatedEmp.setStatus(UserStatus.ACTIVE);
        adminCreatedEmp.setProvider(AuthProvider.LOCAL); // Initially provisioned without Google
        adminCreatedEmp.setProviderId(null);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "admincreated.emp@company.com")
                .subject("google-sub-admin-created")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-admin-created")).thenReturn(claims);
        when(userService.findByEmail("admincreated.emp@company.com")).thenReturn(adminCreatedEmp);
        when(userService.save(any(User.class))).thenReturn(adminCreatedEmp);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-admin-created");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("admin-created-emp-id")).thenReturn("refresh-admin-created");
        when(authUserMapper.toAuthUserDto(adminCreatedEmp)).thenReturn(AuthUserDto.builder().email("admincreated.emp@company.com").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-admin-created");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        assertEquals(AuthProvider.GOOGLE, adminCreatedEmp.getProvider());
        assertEquals("google-sub-admin-created", adminCreatedEmp.getProviderId());
        verify(userService).recordSuccessfulLogin(adminCreatedEmp);
    }

    @Test
    @DisplayName("Test 13: Self-created Employee has: role = EMPLOYEE, status = ACTIVE, provider = GOOGLE")
    void test13_selfCreatedEmployeeHasCorrectFields() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "verified.auto@gmail.com")
                .claim("name", "Verified Self")
                .subject("google-uid-auto-13")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-13")).thenReturn(claims);
        when(userService.findByEmail("verified.auto@gmail.com")).thenThrow(new ResourceNotFoundException("User not found"));

        User savedUser = new User();
        savedUser.setId("auto-id-13");
        savedUser.setEmail("verified.auto@gmail.com");
        savedUser.setRole(UserRole.EMPLOYEE);
        savedUser.setStatus(UserStatus.ACTIVE);
        savedUser.setProvider(AuthProvider.GOOGLE);

        when(userService.save(any(User.class))).thenReturn(savedUser);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-13");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("auto-id-13")).thenReturn("refresh-13");
        when(authUserMapper.toAuthUserDto(any(User.class))).thenReturn(AuthUserDto.builder().role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-13");

        authService.loginWithFirebase(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService, atLeastOnce()).save(captor.capture());
        User captured = captor.getValue();
        assertEquals(UserRole.EMPLOYEE, captured.getRole());
        assertEquals(UserStatus.ACTIVE, captured.getStatus());
        assertEquals(AuthProvider.GOOGLE, captured.getProvider());
        assertEquals("google-uid-auto-13", captured.getProviderId());
        assertEquals("Verified Self", captured.getName());
        assertEquals(RoleDefaults.forRole(UserRole.EMPLOYEE), captured.getPermissions());
    }

    @Test
    @DisplayName("Test 14: Client cannot force elevated role, status, or admin permissions")
    void test14_clientCannotForceElevatedRoleOrPermissions() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "regular.google.user@gmail.com")
                .claim("name", "Attacker Trying Elevation")
                .claim("role", "SUPER_ADMIN") // Attempt to smuggle role in token claims
                .claim("permissions", "ALL")
                .subject("google-sub-14")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-14")).thenReturn(claims);
        when(userService.findByEmail("regular.google.user@gmail.com")).thenThrow(new ResourceNotFoundException("User not found"));

        User savedUser = new User();
        savedUser.setId("user-id-14");
        savedUser.setRole(UserRole.EMPLOYEE);
        when(userService.save(any(User.class))).thenReturn(savedUser);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-14");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("user-id-14")).thenReturn("refresh-14");
        when(authUserMapper.toAuthUserDto(any(User.class))).thenReturn(AuthUserDto.builder().role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-14");

        authService.loginWithFirebase(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService, atLeastOnce()).save(captor.capture());
        User captured = captor.getValue();
        // Server strictly assigns EMPLOYEE and standard employee permissions, ignoring smuggled claims
        assertEquals(UserRole.EMPLOYEE, captured.getRole());
        assertFalse(captured.getPermissions().contains(Permission.ADMIN));
        assertFalse(captured.getPermissions().contains(Permission.AUDIT));
    }

    @Test
    @DisplayName("Test 15: Duplicate email cannot create another User and handles concurrent insert")
    void test15_duplicateEmailHandledSafely() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "concurrent.user@gmail.com")
                .subject("google-sub-15")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-15")).thenReturn(claims);
        User persisted = new User();
        persisted.setId("persisted-15");
        persisted.setEmail("concurrent.user@gmail.com");
        persisted.setRole(UserRole.EMPLOYEE);
        persisted.setStatus(UserStatus.ACTIVE);

        // First lookup misses (two concurrent requests), second lookup finds persisted user
        when(userService.findByEmail("concurrent.user@gmail.com"))
                .thenThrow(new ResourceNotFoundException("User not found"))
                .thenReturn(persisted);

        when(userService.save(any(User.class))).thenThrow(new DuplicateKeyException("E11000 duplicate key error"));
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-15");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("persisted-15")).thenReturn("refresh-15");
        when(authUserMapper.toAuthUserDto(any(User.class))).thenReturn(AuthUserDto.builder().role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-15");

        AuthResponseDto response = authService.loginWithFirebase(request);

        assertNotNull(response);
        assertEquals("employee", response.getUser().getRole());
    }

    @Test
    @DisplayName("Test 16 (Configurable): Self-registration disabled rejects unknown Google user")
    void test16_selfRegistrationDisabledRejectsUnknownGoogleUser() {
        authService.setSelfRegistrationEnabled(false);

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "unknown.disabled@gmail.com")
                .subject("google-sub-16")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-16")).thenReturn(claims);
        when(userService.findByEmail("unknown.disabled@gmail.com")).thenThrow(new ResourceNotFoundException("User not found"));

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-16");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("Google Employee self-registration is currently disabled.", ex.getMessage());
    }

    @Test
    @DisplayName("Test 17 (Configurable): Allowed domains restriction blocks unlisted domain")
    void test17_allowedDomainsRestrictionBlocksUnlistedDomain() {
        authService.setAllowedDomains("company.com, enterprise.org");

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email_verified", true)
                .claim("email", "external.person@gmail.com")
                .subject("google-sub-17")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-17")).thenReturn(claims);
        when(userService.findByEmail("external.person@gmail.com")).thenThrow(new ResourceNotFoundException("User not found"));

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-17");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("Google account domain is not authorized for Employee registration.", ex.getMessage());
    }

    @Test
    @DisplayName("Test 18: Admin-created Employee with valid password logs in successfully")
    void test18_adminCreatedEmployeeWithPassword_loginSucceeds() {
        LoginRequest req = new LoginRequest();
        req.setEmail("employee.pass@company.com");
        req.setPassword("Employee@123");

        User employee = new User();
        employee.setId("emp-pwd-id");
        employee.setEmail("employee.pass@company.com");
        employee.setName("Emp Pass User");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.ACTIVE);
        employee.setPasswordHash("$2a$10$encodedHash123");

        when(userService.findByEmail("employee.pass@company.com")).thenReturn(employee);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("jwt-token-emp-pass");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("emp-pwd-id")).thenReturn("refresh-token-emp-pass");
        when(authUserMapper.toAuthUserDto(employee)).thenReturn(AuthUserDto.builder().email("employee.pass@company.com").role("employee").build());

        AuthResponseDto res = authService.login(req);
        assertNotNull(res);
        assertEquals("jwt-token-emp-pass", res.getAccessToken());
        assertEquals("employee", res.getUser().getRole());
        verify(userService).recordSuccessfulLogin(employee);
    }

    @Test
    @DisplayName("Test 19: Employee login with wrong password throws BadCredentialsException (401)")
    void test19_employeeWithWrongPassword_throwsBadCredentialsException() {
        LoginRequest req = new LoginRequest();
        req.setEmail("employee.pass@company.com");
        req.setPassword("WrongPassword!");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        User employee = new User();
        employee.setId("emp-pwd-id");
        employee.setEmail("employee.pass@company.com");
        when(userService.findByEmail("employee.pass@company.com")).thenReturn(employee);

        assertThrows(BadCredentialsException.class, () -> authService.login(req));
        verify(userService).recordFailedLogin(employee);
    }

    @Test
    @DisplayName("Test 20: Employee login with missing passwordHash throws BadCredentialsException (401)")
    void test20_employeeWithMissingPasswordHash_throwsBadCredentialsException() {
        LoginRequest req = new LoginRequest();
        req.setEmail("google.only.emp@company.com");
        req.setPassword("AnyPassword!");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        User employee = new User();
        employee.setId("google-emp-id");
        employee.setEmail("google.only.emp@company.com");
        when(userService.findByEmail("google.only.emp@company.com")).thenReturn(employee);

        assertThrows(BadCredentialsException.class, () -> authService.login(req));
        verify(userService).recordFailedLogin(employee);
    }

    @Test
    @DisplayName("Test 21: Google/Firebase token with email_verified=false is rejected by AuthService")
    void test21_unverifiedEmailInClaimsRejected() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email", "unverified@gmail.com")
                .claim("email_verified", false)
                .subject("google-sub-unverified")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-unverified")).thenReturn(claims);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-unverified");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("Email address in ID token is not verified", ex.getMessage());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Test 22: Google/Firebase token without email_verified=true claim is rejected by AuthService")
    void test22_missingEmailVerifiedClaimRejected() {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .claim("email", "missingverified@gmail.com")
                .subject("google-sub-missing-verified")
                .build();
        when(firebaseTokenVerifier.verifyIdToken("token-missing-verified")).thenReturn(claims);

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("token-missing-verified");

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
        assertEquals("Email address in ID token is not verified", ex.getMessage());
        verifyNoInteractions(userService);
    }
}

