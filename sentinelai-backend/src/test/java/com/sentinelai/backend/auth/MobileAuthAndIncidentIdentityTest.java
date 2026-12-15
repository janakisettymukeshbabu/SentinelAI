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
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.exception.UnauthorizedException;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.incident.controller.IncidentController;
import com.sentinelai.backend.incident.dto.request.AssignIncidentRequest;
import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.mapper.IncidentMapper;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.incident.service.IncidentService;
import com.sentinelai.backend.incident.service.IncidentServiceImpl;
import com.sentinelai.backend.ioc.controller.IocInvestigationController;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.service.IocInvestigationService;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.remediation.controller.RemediationTaskController;
import com.sentinelai.backend.remediation.service.RemediationTaskService;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MobileAuthAndIncidentIdentityTest {

    @Mock private UserService userService;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private AuthUserMapper authUserMapper;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private FirebaseTokenVerifier firebaseTokenVerifier;
    @Mock private IncidentRepository incidentRepository;
    @Mock private SequenceGeneratorService sequenceGeneratorService;
    @Mock private NotificationService notificationService;

    private AuthServiceImpl authService;
    private IncidentServiceImpl incidentService;
    private IncidentMapper realIncidentMapper;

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

        realIncidentMapper = Mappers.getMapper(IncidentMapper.class);
        incidentService = new IncidentServiceImpl(
                incidentRepository,
                realIncidentMapper,
                userService,
                sequenceGeneratorService,
                notificationService
        );
    }

    @Test
    @DisplayName("1. Authorized Employee Google login succeeds and returns JWT + employee profile")
    void authorizedEmployeeGoogleLoginSucceeds() {
        User employee = buildUser("emp-1", "alice@company.com", "Alice Employee", UserRole.EMPLOYEE);
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("firebase-uid-alice")
                .claim("email", "alice@company.com")
                .claim("email_verified", true)
                .build();

        when(firebaseTokenVerifier.verifyIdToken("valid-google-id-token")).thenReturn(claims);
        when(userService.findByEmail("alice@company.com")).thenReturn(employee);
        when(userService.save(any(User.class))).thenReturn(employee);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("access-jwt");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("emp-1")).thenReturn("refresh-tok");
        when(authUserMapper.toAuthUserDto(employee)).thenReturn(
                AuthUserDto.builder().id("emp-1").email("alice@company.com").name("Alice Employee").role("employee").build());

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("valid-google-id-token");

        AuthResponseDto res = authService.loginWithFirebase(request);
        assertEquals("access-jwt", res.getAccessToken());
        assertEquals("refresh-tok", res.getRefreshToken());
        assertEquals("employee", res.getUser().getRole());
        assertEquals("Alice Employee", res.getUser().getName());
    }

    @Test
    @DisplayName("2. Unauthorized Google account rejected when self-registration is disabled or domain blocked")
    void unauthorizedGoogleAccountRejected() {
        authService.setSelfRegistrationEnabled(false);
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("firebase-uid-unknown")
                .claim("email", "stranger@external.com")
                .claim("email_verified", true)
                .build();

        when(firebaseTokenVerifier.verifyIdToken("unknown-token")).thenReturn(claims);
        when(userService.findByEmail("stranger@external.com")).thenThrow(new ResourceNotFoundException("Not found"));

        FirebaseLoginRequest request = new FirebaseLoginRequest();
        request.setIdToken("unknown-token");

        assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(request));
    }

    @Test
    @DisplayName("3. ISSUE_SOLVER rejected from Employee Google login AND Employee password login flow")
    void issueSolverRejectedFromEmployeeLoginFlows() {
        User solver = buildUser("sol-1", "solver@sentinelai.com", "Bob Solver", UserRole.ISSUE_SOLVER);

        // Google login attempt by ISSUE_SOLVER
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("firebase-uid-solver")
                .claim("email", "solver@sentinelai.com")
                .claim("email_verified", true)
                .build();
        when(firebaseTokenVerifier.verifyIdToken("solver-google-token")).thenReturn(claims);
        when(userService.findByEmail("solver@sentinelai.com")).thenReturn(solver);

        FirebaseLoginRequest fbReq = new FirebaseLoginRequest();
        fbReq.setIdToken("solver-google-token");
        assertThrows(UnauthorizedException.class, () -> authService.loginWithFirebase(fbReq));

        // Employee password endpoint attempt by ISSUE_SOLVER
        when(userService.findByEmail("solver@sentinelai.com")).thenReturn(solver);
        LoginRequest pwdReq = new LoginRequest();
        pwdReq.setEmail("solver@sentinelai.com");
        pwdReq.setPassword("SolverPass123!");
        assertThrows(ForbiddenException.class, () -> authService.loginEmployee(pwdReq));

        // Generic login endpoint with portal="employee" attempt by ISSUE_SOLVER
        pwdReq.setPortal("employee");
        assertThrows(ForbiddenException.class, () -> authService.login(pwdReq));
    }

    @Test
    @DisplayName("4. EMPLOYEE rejected from Issue Solver password login flow; ISSUE_SOLVER succeeds")
    void employeeRejectedFromSolverLoginFlow() {
        User employee = buildUser("emp-1", "emp@sentinelai.com", "Alice Employee", UserRole.EMPLOYEE);
        when(userService.findByEmail("emp@sentinelai.com")).thenReturn(employee);

        LoginRequest empToSolverReq = new LoginRequest();
        empToSolverReq.setEmail("emp@sentinelai.com");
        empToSolverReq.setPassword("EmpPass123!");
        assertThrows(ForbiddenException.class, () -> authService.loginSolver(empToSolverReq));

        User solver = buildUser("sol-1", "solver@sentinelai.com", "Bob Solver", UserRole.ISSUE_SOLVER);
        when(userService.findByEmail("solver@sentinelai.com")).thenReturn(solver);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("solver-jwt");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("sol-1")).thenReturn("solver-refresh");
        when(authUserMapper.toAuthUserDto(solver)).thenReturn(
                AuthUserDto.builder().id("sol-1").email("solver@sentinelai.com").role("issue_solver").build());

        LoginRequest solverReq = new LoginRequest();
        solverReq.setEmail("solver@sentinelai.com");
        solverReq.setPassword("SolverPass123!");
        AuthResponseDto res = authService.loginSolver(solverReq);
        assertEquals("solver-jwt", res.getAccessToken());
        assertEquals("issue_solver", res.getUser().getRole());
    }

    @Test
    @DisplayName("5. Web dashboard login (no portal) preserves existing ADMIN / ANALYST authentication")
    void webDashboardLoginRegressionPreserved() {
        User admin = buildUser("adm-1", "admin@sentinelai.com", "Platform Admin", UserRole.ADMIN);
        when(userService.findByEmail("admin@sentinelai.com")).thenReturn(admin);
        when(jwtTokenProvider.generateAccessToken(any(UserPrincipal.class))).thenReturn("admin-jwt");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(Instant.now().plusSeconds(3600));
        when(refreshTokenService.issue("adm-1")).thenReturn("admin-refresh");
        when(authUserMapper.toAuthUserDto(admin)).thenReturn(
                AuthUserDto.builder().id("adm-1").email("admin@sentinelai.com").role("admin").build());

        LoginRequest webReq = new LoginRequest();
        webReq.setEmail("admin@sentinelai.com");
        webReq.setPassword("AdminPass123!");

        AuthResponseDto res = authService.login(webReq);
        assertEquals("admin-jwt", res.getAccessToken());
        assertEquals("admin", res.getUser().getRole());
    }

    @Test
    @DisplayName("6. Incident creation persists authenticated reporterId and returns real reporter + Unassigned (null) assignee")
    void incidentCreationPersistsReporterAndReturnsRealIdentity() {
        User employee = buildUser("emp-42", "alice@company.com", "Alice Employee", UserRole.EMPLOYEE);
        when(userService.findById("emp-42")).thenReturn(employee);
        when(sequenceGeneratorService.nextFormattedId("incident_seq", "INC")).thenReturn("INC-2026-0007");
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userService.findAdmins()).thenReturn(List.of());

        CreateIncidentRequest req = new CreateIncidentRequest();
        req.setTitle("Suspicious phishing link");
        req.setDescription("Received an email asking for corporate SSO credentials.");
        req.setSeverity("high");
        req.setCategory("phishing");

        IncidentResponse response = incidentService.create(req, "emp-42");

        ArgumentCaptor<Incident> savedCaptor = ArgumentCaptor.forClass(Incident.class);
        verify(incidentRepository).save(savedCaptor.capture());
        assertEquals("emp-42", savedCaptor.getValue().getReporterId());

        assertEquals("emp-42", response.getReporterId());
        assertNotNull(response.getReporter());
        assertEquals("emp-42", response.getReporter().getId());
        assertEquals("Alice Employee", response.getReporter().getName());
        assertEquals("alice@company.com", response.getReporter().getEmail());

        assertNull(response.getAssigneeId());
        assertNull(response.getAssignee());
    }

    @Test
    @DisplayName("7. Incident assignment persists solver assigneeId, returns real solver identity, and blocks unauthorized assignees")
    void incidentAssignmentReturnsRealSolverAndRejectsUnauthorizedAssignees() {
        User admin = buildUser("adm-1", "admin@sentinelai.com", "Admin User", UserRole.ADMIN);
        User solver = buildUser("sol-7", "bob.solver@sentinelai.com", "Bob Solver", UserRole.ISSUE_SOLVER);
        User employee = buildUser("emp-1", "alice@company.com", "Alice Employee", UserRole.EMPLOYEE);

        Incident incident = new Incident();
        incident.setId("INC-2026-0008");
        incident.setReporterId("emp-1");
        incident.setStatus(IncidentStatus.OPEN);
        incident.setDeleted(false);

        when(incidentRepository.findByIdAndDeletedFalse("INC-2026-0008")).thenReturn(Optional.of(incident));
        when(userService.findById("adm-1")).thenReturn(admin);
        when(userService.findById("sol-7")).thenReturn(solver);
        when(userService.findById("emp-1")).thenReturn(employee);
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));

        // Assigning to EMPLOYEE must be rejected
        AssignIncidentRequest badAssign = new AssignIncidentRequest();
        badAssign.setAssigneeId("emp-1");
        assertThrows(BadRequestException.class, () -> incidentService.assign("INC-2026-0008", badAssign, "adm-1"));

        // Assigning to active ISSUE_SOLVER succeeds and returns solver identity
        AssignIncidentRequest goodAssign = new AssignIncidentRequest();
        goodAssign.setAssigneeId("sol-7");
        IncidentResponse res = incidentService.assign("INC-2026-0008", goodAssign, "adm-1");

        assertEquals("sol-7", res.getAssigneeId());
        assertNotNull(res.getAssignee());
        assertEquals("sol-7", res.getAssignee().getId());
        assertEquals("Bob Solver", res.getAssignee().getName());
        assertEquals("bob.solver@sentinelai.com", res.getAssignee().getEmail());
        assertEquals("emp-1", res.getReporterId());
        assertEquals("Alice Employee", res.getReporter().getName());
    }

    @Test
    @DisplayName("8. Legacy incident with missing/deleted reporter handles null gracefully without fabricating identity")
    void legacyIncidentMissingReporterHandledGracefully() {
        User admin = buildUser("adm-1", "admin@sentinelai.com", "Admin User", UserRole.ADMIN);
        Incident legacy = new Incident();
        legacy.setId("INC-LEGACY-1");
        legacy.setReporterId(null);
        legacy.setAssigneeId(null);
        legacy.setStatus(IncidentStatus.OPEN);
        legacy.setDeleted(false);

        when(incidentRepository.findByIdAndDeletedFalse("INC-LEGACY-1")).thenReturn(Optional.of(legacy));
        when(userService.findById("adm-1")).thenReturn(admin);

        IncidentResponse res = incidentService.getById("INC-LEGACY-1", "adm-1");
        assertNull(res.getReporterId());
        assertNull(res.getReporter());
        assertNull(res.getAssigneeId());
        assertNull(res.getAssignee());
    }

    @Test
    @DisplayName("9. Controller RBAC enforces Employee exclusion from Solver APIs (IOC, Remediation, Incident status/assign)")
    void controllerRbacBlocksEmployeeFromSolverApisAndAllowsAuthorizedRoles() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(MethodSecurityTestConfig.class)) {
            IocInvestigationController iocController = ctx.getBean(IocInvestigationController.class);
            RemediationTaskController remediationController = ctx.getBean(RemediationTaskController.class);
            IncidentController incidentController = ctx.getBean(IncidentController.class);

            Authentication employeeAuth = authFor("emp-1", UserRole.EMPLOYEE);
            Authentication solverAuth = authFor("sol-1", UserRole.ISSUE_SOLVER);
            Authentication adminAuth = authFor("adm-1", UserRole.ADMIN);

            // EMPLOYEE rejected from IOC investigations, Remediation, and Incident stats/assign
            SecurityContextHolder.getContext().setAuthentication(employeeAuth);
            CreateIocInvestigationRequest iocReq = new CreateIocInvestigationRequest();
            iocReq.setIncidentId("INC-1");
            iocReq.setIocValue("https://example.com");
            assertThrows(AccessDeniedException.class, () -> iocController.createInvestigation(iocReq, employeeAuth));
            assertThrows(AccessDeniedException.class, () -> iocController.getByIncidentId("INC-1", employeeAuth));
            assertThrows(AccessDeniedException.class, () -> remediationController.getAssigned(0, 20, null, null, employeeAuth));
            assertThrows(AccessDeniedException.class, () -> incidentController.getStats());
            assertThrows(AccessDeniedException.class, () -> incidentController.assign("INC-1", new AssignIncidentRequest(), employeeAuth));

            // ISSUE_SOLVER allowed on IOC & Remediation assigned endpoints, rejected from Incident assign
            SecurityContextHolder.getContext().setAuthentication(solverAuth);
            assertDoesNotThrow(() -> iocController.getByIncidentId("INC-1", solverAuth));
            assertDoesNotThrow(() -> remediationController.getAssigned(0, 20, null, null, solverAuth));
            assertThrows(AccessDeniedException.class, () -> incidentController.assign("INC-1", new AssignIncidentRequest(), solverAuth));

            // ADMIN allowed on Incident assign and stats
            SecurityContextHolder.getContext().setAuthentication(adminAuth);
            assertDoesNotThrow(() -> incidentController.getStats());
            assertDoesNotThrow(() -> incidentController.assign("INC-1", new AssignIncidentRequest(), adminAuth));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private User buildUser(String id, String email, String name, UserRole role) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setName(name);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setDeleted(false);
        u.setPermissions(RoleDefaults.forRole(role));
        return u;
    }

    private Authentication authFor(String userId, UserRole role) {
        List<SimpleGrantedAuthority> authorities = new java.util.ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        RoleDefaults.forRole(role).forEach(p -> authorities.add(new SimpleGrantedAuthority(p.getValue())));
        return new TestingAuthenticationToken(userId, null, authorities);
    }

    @Configuration
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
        @Bean
        IocInvestigationService iocInvestigationService() {
            return mock(IocInvestigationService.class);
        }

        @Bean
        RemediationTaskService remediationTaskService() {
            RemediationTaskService svc = mock(RemediationTaskService.class);
            when(svc.getAssignedTasks(any(), any())).thenReturn(org.springframework.data.domain.Page.empty());
            return svc;
        }

        @Bean
        IncidentService incidentService() {
            return mock(IncidentService.class);
        }

        @Bean
        IocInvestigationController iocInvestigationController(IocInvestigationService svc) {
            return new IocInvestigationController(svc);
        }

        @Bean
        RemediationTaskController remediationTaskController(RemediationTaskService svc) {
            return new RemediationTaskController(svc);
        }

        @Bean
        IncidentController incidentController(IncidentService svc) {
            return new IncidentController(svc);
        }
    }
}
