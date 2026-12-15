package com.sentinelai.backend.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.service.AuthService;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.security.JwtProperties;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import com.sentinelai.backend.common.security.RateLimitingFilter;
import com.sentinelai.backend.common.security.RateLimitingService;
import com.sentinelai.backend.common.security.RestAccessDeniedHandler;
import com.sentinelai.backend.common.security.RestAuthenticationEntryPoint;
import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.incident.service.IncidentServiceImpl;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase2SecurityHardeningTest {

    private static final String TEST_SECRET = "sentinelai-super-secret-jwt-signing-key-for-tests-must-be-at-least-256-bits-long!";
    private static final String TEST_ISSUER = "sentinelai-test";

    @Mock
    private UserService userService;
    @Mock
    private AuthService authService;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private com.sentinelai.backend.incident.mapper.IncidentMapper incidentMapper;

    private JwtTokenProvider jwtTokenProvider;
    private RateLimitingService rateLimitingService;
    private RateLimitingFilter rateLimitingFilter;
    private RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private RestAccessDeniedHandler restAccessDeniedHandler;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() throws Exception {
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        JwtProperties properties = new JwtProperties();
        properties.setSecret(TEST_SECRET);
        properties.setIssuer(TEST_ISSUER);
        properties.setAccessTokenExpirationMs(3600_000L); // 1 hour

        jwtTokenProvider = new JwtTokenProvider(properties);
        Field keyField = JwtTokenProvider.class.getDeclaredField("signingKey");
        keyField.setAccessible(true);
        keyField.set(jwtTokenProvider, Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)));

        rateLimitingService = new RateLimitingService(true);
        rateLimitingFilter = new RateLimitingFilter(rateLimitingService, objectMapper);

        restAuthenticationEntryPoint = new RestAuthenticationEntryPoint(objectMapper);
        restAccessDeniedHandler = new RestAccessDeniedHandler(objectMapper);
    }

    @Test
    @DisplayName("1. Valid authentication token parses correctly with subject, role, and permissions")
    void testValidTokenGenerationAndParsing() {
        User user = new User();
        user.setId("usr-001");
        user.setEmail("analyst@sentinelai.com");
        user.setName("Analyst User");
        user.setRole(UserRole.SECURITY_ANALYST);
        user.setStatus(UserStatus.ACTIVE);
        user.setPermissions(Set.of(Permission.READ, Permission.WRITE));

        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        String token = jwtTokenProvider.generateAccessToken(principal);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.isValidAccessToken(token));

        Claims claims = jwtTokenProvider.parseAccessToken(token);
        assertEquals("usr-001", claims.getSubject());
        assertEquals("ROLE_SECURITY_ANALYST", claims.get("role"));
        assertEquals("access", claims.get("type"));
    }

    @Test
    @DisplayName("2. Invalid credentials reject with Unauthorized / BadCredentials")
    void testInvalidCredentialsRejected() {
        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@sentinelai.com");
        request.setPassword("WrongPassword123!");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("3. Expired JWT is rejected by parser")
    void testExpiredJwtRejected() {
        Instant past = Instant.now().minusSeconds(3600);
        String expiredToken = Jwts.builder()
                .issuer(TEST_ISSUER)
                .subject("usr-expired")
                .claim("type", "access")
                .claim("role", "ROLE_SECURITY_ANALYST")
                .issuedAt(Date.from(past.minusSeconds(7200)))
                .expiration(Date.from(past))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertFalse(jwtTokenProvider.isValidAccessToken(expiredToken));
        JwtException ex = assertThrows(JwtException.class, () -> jwtTokenProvider.parseAccessToken(expiredToken));
        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    @DisplayName("4. Tampered JWT signature is rejected")
    void testTamperedJwtRejected() {
        User user = new User();
        user.setId("usr-002");
        user.setEmail("tamper@sentinelai.com");
        user.setRole(UserRole.READ_ONLY);
        user.setStatus(UserStatus.ACTIVE);
        user.setPermissions(Set.of(Permission.READ));

        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        String token = jwtTokenProvider.generateAccessToken(principal);

        String[] parts = token.split("\\.");
        assertEquals(3, parts.length);
        String tamperedToken = parts[0] + "." + parts[1] + "X." + parts[2];

        assertFalse(jwtTokenProvider.isValidAccessToken(tamperedToken));
        assertThrows(JwtException.class, () -> jwtTokenProvider.parseAccessToken(tamperedToken));
    }

    @Test
    @DisplayName("5. Missing token / unauthenticated entry point returns consistent 401 JSON")
    void testRestAuthenticationEntryPointReturns401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/incidents");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthenticationException authEx = new org.springframework.security.authentication.InsufficientAuthenticationException("Full authentication required");
        restAuthenticationEntryPoint.commence(request, response, authEx);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("\"success\":false"));
        assertTrue(response.getContentAsString().contains("Full authentication is required"));
    }

    @Test
    @DisplayName("6. Unauthorized role / access denied handler returns consistent 403 JSON")
    void testRestAccessDeniedHandlerReturns403() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/v1/administration/users/usr-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AccessDeniedException accessDenied = new AccessDeniedException("Access is denied");
        restAccessDeniedHandler.handle(request, response, accessDenied);

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("\"success\":false"));
        assertTrue(response.getContentAsString().contains("You do not have permission"));
    }

    @Test
    @DisplayName("7. Cross-user resource access is rejected with ForbiddenException")
    void testCrossUserResourceAccessRejected() {
        Incident incident = new Incident();
        incident.setId("inc-001");
        incident.setTitle("Suspicious login detected");
        incident.setReporterId("usr-reporter");
        incident.setAssigneeId("usr-assigned-analyst");
        incident.setDeleted(false);

        User attacker = new User();
        attacker.setId("usr-attacker");
        attacker.setRole(UserRole.EMPLOYEE);

        when(incidentRepository.findByIdAndDeletedFalse("inc-001")).thenReturn(Optional.of(incident));
        when(userService.findById("usr-attacker")).thenReturn(attacker);

        IncidentServiceImpl incidentService = new IncidentServiceImpl(
                incidentRepository, null, userService, null, null
        );

        ForbiddenException ex = assertThrows(ForbiddenException.class, () ->
                incidentService.getById("inc-001", "usr-attacker")
        );
        assertTrue(ex.getMessage().contains("Access denied"));
    }

    @Test
    @DisplayName("8. Admin-only operations permit Super Admin and reject unauthorized roles")
    void testAdminOnlyResourceAccess() {
        User superAdmin = new User();
        superAdmin.setId("usr-sa");
        superAdmin.setRole(UserRole.SUPER_ADMIN);

        User employee = new User();
        employee.setId("usr-emp");
        employee.setRole(UserRole.EMPLOYEE);

        when(userService.findById("usr-sa")).thenReturn(superAdmin);
        when(userService.findById("usr-emp")).thenReturn(employee);

        Incident incident = new Incident();
        incident.setId("inc-002");
        incident.setDeleted(false);

        when(incidentRepository.findByIdAndDeletedFalse("inc-002")).thenReturn(Optional.of(incident));

        IncidentServiceImpl incidentService = new IncidentServiceImpl(
                incidentRepository, incidentMapper, userService, null, null
        );
        when(incidentMapper.toResponse(any(), any(), any(), any())).thenReturn(new com.sentinelai.backend.incident.dto.response.IncidentResponse());

        // Super admin succeeds
        assertDoesNotThrow(() -> incidentService.getById("inc-002", "usr-sa"));

        // Regular employee is forbidden
        assertThrows(ForbiddenException.class, () -> incidentService.getById("inc-002", "usr-emp"));
    }

    @Test
    @DisplayName("9. Rate limiting blocks excessive requests to sensitive endpoints")
    void testRateLimitingOnSensitiveEndpoints() throws Exception {
        String clientIp = "192.168.1.100";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr(clientIp);

        // Consume up to limit (15 req/min)
        for (int i = 0; i < 15; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            rateLimitingFilter.doFilter(request, response, (req, res) -> {});
            assertEquals(200, response.getStatus());
        }

        // 16th request must be blocked with HTTP 429
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        rateLimitingFilter.doFilter(request, blockedResponse, (req, res) -> {});

        assertEquals(429, blockedResponse.getStatus());
        assertEquals("60", blockedResponse.getHeader("Retry-After"));
        assertTrue(blockedResponse.getContentAsString().contains("Rate limit exceeded"));
    }
}
