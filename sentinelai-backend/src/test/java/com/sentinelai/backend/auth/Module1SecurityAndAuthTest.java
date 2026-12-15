package com.sentinelai.backend.auth;

import com.nimbusds.jwt.JWTClaimsSet;
import com.sentinelai.backend.administration.dto.request.CreateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserRequest;
import com.sentinelai.backend.administration.dto.response.CreateUserResponse;
import com.sentinelai.backend.administration.repository.AdminUserRepository;
import com.sentinelai.backend.administration.service.AdminUserServiceImpl;
import com.sentinelai.backend.auth.dto.request.FirebaseLoginRequest;
import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.dto.request.UpdateProfileRequest;
import com.sentinelai.backend.auth.dto.response.AuthResponseDto;
import com.sentinelai.backend.auth.dto.response.AuthUserDto;
import com.sentinelai.backend.administration.mapper.AdminUserMapper;
import com.sentinelai.backend.auth.mapper.AuthUserMapper;
import com.sentinelai.backend.auth.oauth2.FirebaseTokenVerifier;
import com.sentinelai.backend.auth.repository.PasswordResetTokenRepository;
import com.sentinelai.backend.auth.service.AuthServiceImpl;
import com.sentinelai.backend.auth.service.RefreshTokenService;
import com.sentinelai.backend.common.exception.ConflictException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.incident.dto.request.IncidentFilterRequest;
import com.sentinelai.backend.incident.mapper.IncidentMapper;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.incident.service.IncidentServiceImpl;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Module1SecurityAndAuthTest {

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
    @Mock
    private AdminUserRepository adminUserRepository;
    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private IncidentMapper incidentMapper;
    @Mock
    private SequenceGeneratorService sequenceGeneratorService;
    @Mock
    private NotificationService notificationService;

    private AuthServiceImpl authService;
    private AdminUserServiceImpl adminUserService;
    private IncidentServiceImpl incidentService;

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

        adminUserService = new AdminUserServiceImpl(
                userService,
                adminUserRepository,
                adminUserMapper,
                passwordEncoder,
                refreshTokenService
        );

        incidentService = new IncidentServiceImpl(
                incidentRepository,
                incidentMapper,
                userService,
                sequenceGeneratorService,
                notificationService
        );
    }

    @Test
    @DisplayName("Admin creates Issue Solver with valid BCrypt hashed password")
    void adminCanCreateIssueSolverWithBcryptPassword() {
        CreateUserRequest req = new CreateUserRequest();
        req.setName("Solver One");
        req.setEmail("solver1@sentinelai.com");
        req.setRole("ISSUE_SOLVER");
        req.setPassword("SecureSolver123!");
        req.setConfirmPassword("SecureSolver123!");

        when(userService.existsByEmail("solver1@sentinelai.com")).thenReturn(false);
        when(passwordEncoder.encode("SecureSolver123!")).thenReturn("");

        User savedUser = new User();
        savedUser.setId("solver-id-1");
        savedUser.setName("Solver One");
        savedUser.setEmail("solver1@sentinelai.com");
        savedUser.setRole(UserRole.ISSUE_SOLVER);
        savedUser.setPasswordHash("");

        when(userService.save(any(User.class))).thenReturn(savedUser);

        CreateUserResponse res = adminUserService.create(req);
        assertNotNull(res);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).save(captor.capture());
        User captured = captor.getValue();

        assertEquals(UserRole.ISSUE_SOLVER, captured.getRole());
        assertEquals("", captured.getPasswordHash());
        assertNotEquals("SecureSolver123!", captured.getPasswordHash());
    }

    @Test
    @DisplayName("Admin creates Employee with BCrypt password")
    void adminCanCreateEmployeeWithPassword() {
        CreateUserRequest req = new CreateUserRequest();
        req.setName("Employee One");
        req.setEmail("emp1@sentinelai.com");
        req.setRole("EMPLOYEE");
        req.setPassword("EmployeePass123!");
        req.setConfirmPassword("EmployeePass123!");

        when(userService.existsByEmail("emp1@sentinelai.com")).thenReturn(false);
        when(passwordEncoder.encode("EmployeePass123!")).thenReturn("$2a$10$encodedEmployeePass");

        User savedUser = new User();
        savedUser.setId("emp-id-1");
        savedUser.setName("Employee One");
        savedUser.setEmail("emp1@sentinelai.com");
        savedUser.setRole(UserRole.EMPLOYEE);
        savedUser.setPasswordHash("$2a$10$encodedEmployeePass");

        when(userService.save(any(User.class))).thenReturn(savedUser);

        CreateUserResponse res = adminUserService.create(req);
        assertNotNull(res);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).save(captor.capture());
        User captured = captor.getValue();

        assertEquals(UserRole.EMPLOYEE, captured.getRole());
        assertEquals("$2a$10$encodedEmployeePass", captured.getPasswordHash());
        assertEquals(AuthProvider.LOCAL, captured.getProvider());
    }

    @Test
    @DisplayName("Duplicate email registration returns 409 ConflictException")
    void duplicateEmailReturnsConflictException() {
        CreateUserRequest req = new CreateUserRequest();
        req.setName("Duplicate User");
        req.setEmail("existing@sentinelai.com");
        req.setRole("EMPLOYEE");
        req.setPassword("EmployeePass123!");
        req.setConfirmPassword("EmployeePass123!");

        when(userService.existsByEmail("existing@sentinelai.com")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class, () -> adminUserService.create(req));
        assertEquals("A user with this email already exists", ex.getMessage());
    }

    @Test
    @DisplayName("Employee password login succeeds with valid credentials")
    void employeePasswordLoginSucceeds() {
        LoginRequest req = new LoginRequest();
        req.setEmail("emp@sentinelai.com");
        req.setPassword("EmployeePass123!");

        User employee = new User();
        employee.setId("emp-1");
        employee.setEmail("emp@sentinelai.com");
        employee.setName("Employee User");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.ACTIVE);
        employee.setPasswordHash("$2a$10$encodedEmployeePass");

        when(userService.findByEmail("emp@sentinelai.com")).thenReturn(employee);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("access-token-emp");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("emp-1")).thenReturn("refresh-token-emp");
        when(authUserMapper.toAuthUserDto(employee)).thenReturn(AuthUserDto.builder().email("emp@sentinelai.com").role("employee").build());

        AuthResponseDto res = authService.login(req);
        assertNotNull(res);
        assertEquals("access-token-emp", res.getAccessToken());
        assertEquals("refresh-token-emp", res.getRefreshToken());
    }

    @Test
    @DisplayName("Employee password login fails when account is inactive")
    void employeePasswordLoginInactiveFails() {
        LoginRequest req = new LoginRequest();
        req.setEmail("emp@sentinelai.com");
        req.setPassword("EmployeePass123!");

        User employee = new User();
        employee.setId("emp-1");
        employee.setEmail("emp@sentinelai.com");
        employee.setRole(UserRole.EMPLOYEE);
        employee.setStatus(UserStatus.INACTIVE);

        when(userService.findByEmail("emp@sentinelai.com")).thenReturn(employee);

        UnauthorizedException ex = assertThrows(UnauthorizedException.class, () -> authService.login(req));
        assertEquals("Account is inactive or disabled. Please contact your administrator.", ex.getMessage());
    }

    @Test
    @DisplayName("Issue Solver password login succeeds")
    void issueSolverPasswordLoginSucceeds() {
        LoginRequest req = new LoginRequest();
        req.setEmail("solver@sentinelai.com");
        req.setPassword("SolverPass123!");

        User solver = new User();
        solver.setId("solver-1");
        solver.setEmail("solver@sentinelai.com");
        solver.setName("Solver User");
        solver.setRole(UserRole.ISSUE_SOLVER);
        solver.setStatus(UserStatus.ACTIVE);
        solver.setPasswordHash("");
        solver.setPermissions(Set.of(Permission.READ, Permission.WRITE));

        when(userService.findByEmail("solver@sentinelai.com")).thenReturn(solver);
        when(userService.isLocked(eq(solver), any())).thenReturn(false);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("access.jwt.token");
        when(refreshTokenService.issue("solver-1")).thenReturn("refresh-token-xyz");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));

        AuthResponseDto res = authService.login(req);
        assertNotNull(res);
        assertEquals("access.jwt.token", res.getAccessToken());
        assertEquals("refresh-token-xyz", res.getRefreshToken());
        verify(userService).recordSuccessfulLogin(solver);
    }

    @Test
    @DisplayName("PUT /api/v1/auth/me updates only own profile name safely")
    void updateProfileUpdatesOnlyOwnName() {
        User user = new User();
        user.setId("user-123");
        user.setEmail("user@example.com");
        user.setName("Old Name");
        user.setRole(UserRole.ISSUE_SOLVER);
        user.setStatus(UserStatus.ACTIVE);
        user.setPermissions(Set.of(Permission.READ));
        user.setPasswordHash("");

        when(userService.findById("user-123")).thenReturn(user);
        when(userService.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateProfileRequest updateReq = new UpdateProfileRequest();
        updateReq.setName("New Full Name");

        User updated = authService.updateProfile("user-123", updateReq);

        assertEquals("New Full Name", updated.getName());
        assertEquals(UserRole.ISSUE_SOLVER, updated.getRole()); // role untouched
        assertEquals(UserStatus.ACTIVE, updated.getStatus()); // status untouched
        assertEquals("user@example.com", updated.getEmail()); // email untouched
        assertEquals("", updated.getPasswordHash()); // password hash untouched
        assertEquals(Set.of(Permission.READ), updated.getPermissions()); // permissions untouched
    }

    @Test
    @DisplayName("authentication.getName() maps to user ID from UserPrincipal")
    void authenticationGetNameMapsToUserId() {
        User user = new User();
        user.setId("user-stable-id-999");
        user.setEmail("test@domain.com");
        user.setName("Test User");
        user.setRole(UserRole.EMPLOYEE);
        user.setStatus(UserStatus.ACTIVE);

        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        assertEquals("user-stable-id-999", principal.getUsername());
        assertEquals("user-stable-id-999", principal.getId());
        assertEquals("user-stable-id-999", principal.getName());
    }

    @Test
    @DisplayName("Issue Solver search automatically scopes assigneeId to caller actorId")
    void issueSolverSearchAutomaticallyScopesAssigneeId() {
        User solver = new User();
        solver.setId("solver-42");
        solver.setRole(UserRole.ISSUE_SOLVER);

        when(userService.findById("solver-42")).thenReturn(solver);
        when(incidentRepository.search(any(), any(), any(), eq("solver-42"), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        IncidentFilterRequest filter = new IncidentFilterRequest();
        // The solver passes no assignee in the request
        Page<?> result = incidentService.search(filter, PageRequest.of(0, 10), "solver-42");

        assertNotNull(result);
        verify(incidentRepository).search(
                any(), any(), any(),
                eq("solver-42"), // automatically scoped!
                any(), any(), any(), any(), any()
        );
    }

    @Test
    @DisplayName("Issue Solver A can access own incident, but 403 Forbidden accessing Solver B incident")
    void issueSolverOwnershipEnforcedOnGetById() {
        User solverA = new User();
        solverA.setId("solver-A");
        solverA.setRole(UserRole.ISSUE_SOLVER);

        when(userService.findById("solver-A")).thenReturn(solverA);

        Incident incidentA = new Incident();
        incidentA.setId("INC-001");
        incidentA.setAssigneeId("solver-A");
        incidentA.setStatus(IncidentStatus.ASSIGNED);

        Incident incidentB = new Incident();
        incidentB.setId("INC-002");
        incidentB.setAssigneeId("solver-B");
        incidentB.setStatus(IncidentStatus.ASSIGNED);

        when(incidentRepository.findByIdAndDeletedFalse("INC-001")).thenReturn(Optional.of(incidentA));
        when(incidentRepository.findByIdAndDeletedFalse("INC-002")).thenReturn(Optional.of(incidentB));

        // Solver A accessing own incident -> Succeeds
        assertDoesNotThrow(() -> incidentService.getById("INC-001", "solver-A"));

        // Solver A accessing Solver B incident -> Throws 403 ForbiddenException
        ForbiddenException ex = assertThrows(ForbiddenException.class, () -> incidentService.getById("INC-002", "solver-A"));
        assertTrue(ex.getMessage().contains("Access denied"));
    }
}