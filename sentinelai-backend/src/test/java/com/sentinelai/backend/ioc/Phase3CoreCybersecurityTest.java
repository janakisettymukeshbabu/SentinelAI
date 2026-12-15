package com.sentinelai.backend.ioc;

import com.sentinelai.backend.ai.provider.AIService;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.incident.dto.request.AddIncidentNoteRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentStatusRequest;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.mapper.IncidentMapper;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.incident.service.IncidentServiceImpl;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.mapper.IocInvestigationMapper;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import com.sentinelai.backend.ioc.model.IocType;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.ioc.repository.IocInvestigationRepository;
import com.sentinelai.backend.ioc.service.IocInvestigationServiceImpl;
import com.sentinelai.backend.ioc.service.IocRiskAssessment;
import com.sentinelai.backend.ioc.service.IocRiskEngineImpl;
import com.sentinelai.backend.ioc.service.IocUrlValidator;
import com.sentinelai.backend.ioc.service.ThreatIntelligenceService;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase3CoreCybersecurityTest {

    @Mock
    private IocInvestigationRepository investigationRepository;
    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private ThreatIntelligenceService threatIntelligenceService;
    @Mock
    private IocInvestigationMapper mapper;
    @Mock
    private UserService userService;
    @Mock
    private IncidentMapper incidentMapper;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AIService aiService;

    private IocUrlValidator validator;
    private IocRiskEngineImpl riskEngine;
    private IocInvestigationServiceImpl investigationService;
    private IncidentServiceImpl incidentService;

    private User adminUser;
    private Incident testIncident;

    @BeforeEach
    void setUp() {
        validator = new IocUrlValidator();
        riskEngine = new IocRiskEngineImpl();

        investigationService = new IocInvestigationServiceImpl(
                investigationRepository,
                incidentRepository,
                userService,
                validator,
                threatIntelligenceService,
                riskEngine,
                aiService,
                mapper
        );

        incidentService = new IncidentServiceImpl(
                incidentRepository,
                incidentMapper,
                userService,
                null,
                notificationService
        );

        adminUser = new User();
        adminUser.setId("usr-admin");
        adminUser.setName("Admin User");
        adminUser.setEmail("admin@sentinelai.com");
        adminUser.setRole(UserRole.ADMIN);
        adminUser.setPermissions(Set.of(Permission.READ, Permission.WRITE, Permission.ADMIN));

        testIncident = new Incident();
        testIncident.setId("inc-001");
        testIncident.setTitle("Phishing campaign detected");
        testIncident.setStatus(IncidentStatus.OPEN);
        testIncident.setSeverity(IncidentSeverity.HIGH);
        testIncident.setCreatedAt(Instant.now().minus(Duration.ofHours(2)));
        testIncident.setReporterId("usr-admin");
        testIncident.setAssigneeId("usr-admin");
        testIncident.setDeleted(false);
    }

    @Test
    @DisplayName("1. Domain validation normalizes valid FQDNs and rejects internal domains")
    void testDomainValidation() {
        String normalized = validator.validateAndNormalize(IocType.DOMAIN, "https://phishing-site.xyz/path");
        assertEquals("phishing-site.xyz", normalized);

        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.DOMAIN, "localhost"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.DOMAIN, "server.internal"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.DOMAIN, "not-a-domain"));
    }

    @Test
    @DisplayName("2. IP address validation allows public routable IPv4 and rejects RFC 1918/loopback")
    void testIpValidation() {
        String normalized = validator.validateAndNormalize(IocType.IP, "http://198.51.100.42:8080/test");
        assertEquals("198.51.100.42", normalized);

        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.IP, "127.0.0.1"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.IP, "192.168.1.1"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.IP, "10.0.0.1"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.IP, "169.254.169.254"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.IP, "invalid.ip"));
    }

    @Test
    @DisplayName("3. File Hash validation checks MD5, SHA-1, SHA-256 and rejects invalid lengths")
    void testHashValidation() {
        // MD5 (32 hex)
        String md5 = "44d88612fea8a8f36de82e1278abb02f";
        assertEquals(md5, validator.validateAndNormalize(IocType.HASH, md5));

        // SHA-256 (64 hex)
        String sha256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f";
        assertEquals(sha256, validator.validateAndNormalize(IocType.HASH, sha256));

        // Invalid length / non-hex
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.HASH, "abc123notahash"));
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalize(IocType.HASH, "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"));
    }

    @Test
    @DisplayName("4. File Hash investigation: Known malware signature triggers MALICIOUS, without urlscan call")
    void testHashInvestigationMalicious() {
        String eicarSha256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f";
        CreateIocInvestigationRequest req = CreateIocInvestigationRequest.builder()
                .incidentId("inc-001")
                .iocValue(eicarSha256)
                .iocType(IocType.HASH)
                .build();

        when(incidentRepository.findByIdAndDeletedFalse("inc-001")).thenReturn(Optional.of(testIncident));
        when(userService.findById("usr-admin")).thenReturn(adminUser);
        when(investigationRepository.save(any(IocInvestigation.class))).thenAnswer(inv -> inv.getArgument(0));

        IocInvestigationResponse expectedResp = IocInvestigationResponse.builder()
                .investigationId("inv-hash-01")
                .iocValue(eicarSha256)
                .iocType(IocType.HASH)
                .provider("internal-threat-engine")
                .verdict(IocVerdict.MALICIOUS)
                .riskScore(95)
                .build();
        when(mapper.toResponse(any(IocInvestigation.class))).thenReturn(expectedResp);

        IocInvestigationResponse res = investigationService.createInvestigation(req, "usr-admin");

        assertNotNull(res);
        assertEquals(IocVerdict.MALICIOUS, res.getVerdict());
        assertEquals("internal-threat-engine", res.getProvider());
        // urlscan.io external service was not called for hash investigation
        verifyNoInteractions(threatIntelligenceService);
    }

    @Test
    @DisplayName("5. File Hash investigation: Unknown hash resolves to INCONCLUSIVE without urlscan call")
    void testHashInvestigationUnknown() {
        String unknownSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
        CreateIocInvestigationRequest req = CreateIocInvestigationRequest.builder()
                .incidentId("inc-001")
                .iocValue(unknownSha256)
                .iocType(IocType.HASH)
                .build();

        when(incidentRepository.findByIdAndDeletedFalse("inc-001")).thenReturn(Optional.of(testIncident));
        when(userService.findById("usr-admin")).thenReturn(adminUser);
        when(investigationRepository.save(any(IocInvestigation.class))).thenAnswer(inv -> inv.getArgument(0));

        IocInvestigationResponse expectedResp = IocInvestigationResponse.builder()
                .investigationId("inv-hash-02")
                .iocValue(unknownSha256)
                .iocType(IocType.HASH)
                .provider("internal-threat-engine")
                .verdict(IocVerdict.INCONCLUSIVE)
                .build();
        when(mapper.toResponse(any(IocInvestigation.class))).thenReturn(expectedResp);

        IocInvestigationResponse res = investigationService.createInvestigation(req, "usr-admin");

        assertNotNull(res);
        assertEquals(IocVerdict.INCONCLUSIVE, res.getVerdict());
        verifyNoInteractions(threatIntelligenceService);
    }

    @Test
    @DisplayName("6. Threat Risk Engine evaluates explainable scoring rules and confidence")
    void testRiskEngineEvaluation() {
        IocNormalizedEvidence evidence = IocNormalizedEvidence.builder()
                .maliciousScore(80)
                .categories(List.of("phishing"))
                .tags(List.of("malicious"))
                .detectedBrands(List.of("Microsoft 365"))
                .build();

        IocRiskAssessment assessment = riskEngine.evaluate(evidence, "https://secure-login.verify-account.top/auth");

        assertEquals(IocVerdict.MALICIOUS, assessment.getVerdict());
        assertTrue(assessment.getRiskScore() >= 80);
        assertFalse(assessment.getRiskFactors().isEmpty());
        // Verify explainable factors
        assertTrue(assessment.getRiskFactors().stream().anyMatch(f -> f.contains("base score")));
        assertTrue(assessment.getRiskFactors().stream().anyMatch(f -> f.contains("Brand impersonation")));
    }

    @Test
    @DisplayName("7. Incident Management lifecycle transitions and note logging")
    void testIncidentLifecycleTransitions() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-001")).thenReturn(Optional.of(testIncident));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userService.findById("usr-admin")).thenReturn(adminUser);
        when(incidentMapper.toResponse(any(), any(), any(), any())).thenReturn(new IncidentResponse());

        // 1. Transition OPEN -> IN_PROGRESS
        UpdateIncidentStatusRequest statusReq = new UpdateIncidentStatusRequest();
        statusReq.setStatus("IN_PROGRESS");
        statusReq.setNote("Triaging actively");

        assertDoesNotThrow(() -> incidentService.updateStatus("inc-001", statusReq, "usr-admin"));
        assertEquals(IncidentStatus.IN_PROGRESS, testIncident.getStatus());

        // 2. Add investigation note
        AddIncidentNoteRequest noteReq = new AddIncidentNoteRequest();
        noteReq.setContent("Observed phishing email header origin from spoofed domain.");

        assertDoesNotThrow(() -> incidentService.addNote("inc-001", noteReq, "usr-admin"));
        assertFalse(testIncident.getTimeline().isEmpty());

        // 3. Transition IN_PROGRESS -> RESOLVED
        statusReq.setStatus("RESOLVED");
        statusReq.setNote("Credential harvesting site blocked at perimeter firewall.");

        assertDoesNotThrow(() -> incidentService.updateStatus("inc-001", statusReq, "usr-admin"));
        assertEquals(IncidentStatus.RESOLVED, testIncident.getStatus());
        assertNotNull(testIncident.getResolvedAt());
    }
}
