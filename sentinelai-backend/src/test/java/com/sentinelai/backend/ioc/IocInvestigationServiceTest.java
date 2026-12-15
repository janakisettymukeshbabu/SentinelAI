package com.sentinelai.backend.ioc;

import com.sentinelai.backend.ai.provider.AIPromptContext;
import com.sentinelai.backend.ai.provider.AIService;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.ioc.client.UrlscanClient;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.mapper.IocInvestigationMapper;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import com.sentinelai.backend.ioc.model.IocInvestigationStatus;
import com.sentinelai.backend.ioc.model.IocType;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.ioc.repository.IocInvestigationRepository;
import com.sentinelai.backend.ioc.service.IocInvestigationServiceImpl;
import com.sentinelai.backend.ioc.service.IocRiskAssessment;
import com.sentinelai.backend.ioc.service.IocRiskEngine;
import com.sentinelai.backend.ioc.service.IocUrlValidator;
import com.sentinelai.backend.ioc.service.RiskAssessmentService;
import com.sentinelai.backend.ioc.service.ThreatIntelligenceService;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IocInvestigationServiceTest {

    @Mock
    private IocInvestigationRepository investigationRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private UserService userService;

    @Spy
    private IocUrlValidator urlValidator = new IocUrlValidator();

    @Mock
    private ThreatIntelligenceService threatIntelligenceService;

    @Mock
    private RiskAssessmentService riskAssessmentService;

    @Mock
    private AIService aiService;

    @Spy
    private IocInvestigationMapper mapper = new IocInvestigationMapper();

    @InjectMocks
    private IocInvestigationServiceImpl service;

    private Incident sampleIncident;
    private User assignedSolver;
    private User unassignedSolver;
    private User adminUser;
    private User employeeUser;

    @BeforeEach
    void setUp() {
        sampleIncident = new Incident();
        sampleIncident.setId("inc-123");
        sampleIncident.setTitle("Phishing email reported");
        sampleIncident.setAssigneeId("solver-1");

        assignedSolver = new User();
        assignedSolver.setId("solver-1");
        assignedSolver.setRole(UserRole.ISSUE_SOLVER);
        assignedSolver.setName("Solver John");
        assignedSolver.setEmail("solver.john@example.com");

        unassignedSolver = new User();
        unassignedSolver.setId("solver-2");
        unassignedSolver.setRole(UserRole.ISSUE_SOLVER);
        unassignedSolver.setName("Solver Other");
        unassignedSolver.setEmail("solver.other@example.com");

        adminUser = new User();
        adminUser.setId("admin-1");
        adminUser.setRole(UserRole.ADMIN);
        adminUser.setName("Admin Sarah");
        adminUser.setEmail("admin.sarah@example.com");

        employeeUser = new User();
        employeeUser.setId("emp-1");
        employeeUser.setRole(UserRole.EMPLOYEE);
        employeeUser.setName("Emp Alice");
        employeeUser.setEmail("emp.alice@example.com");
    }

    @Test
    @DisplayName("Assigned issue solver can conduct IOC investigation")
    void testAssignedSolverSuccess() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(threatIntelligenceService.isAvailable()).thenReturn(false);
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(70)
                        .riskLevel(RiskLevel.HIGH)
                        .verdict(IocVerdict.SUSPICIOUS)
                        .riskFactors(List.of("Suspicious keyword found"))
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://suspicious-login.com/verify")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");

        assertNotNull(response);
        assertEquals(IocVerdict.SUSPICIOUS, response.getVerdict());
        assertEquals(RiskLevel.HIGH, response.getRiskLevel());
        assertEquals(70, response.getRiskScore());
        verify(incidentRepository).save(sampleIncident);
        assertTrue(sampleIncident.getIocIndicators().contains("https://suspicious-login.com/verify"));
    }

    @Test
    @DisplayName("Unassigned solver is forbidden from investigating incident")
    void testUnassignedSolverForbidden() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-2")).thenReturn(unassignedSolver);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://suspicious.com")
                .iocType(IocType.URL)
                .build();

        assertThrows(ForbiddenException.class, () -> service.createInvestigation(request, "solver-2"));
    }

    @Test
    @DisplayName("Employee role cannot run IOC investigation")
    void testEmployeeForbidden() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("emp-1")).thenReturn(employeeUser);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://suspicious.com")
                .iocType(IocType.URL)
                .build();

        assertThrows(ForbiddenException.class, () -> service.createInvestigation(request, "emp-1"));
    }

    @Test
    @DisplayName("Admin role can investigate any incident; unconfigured provider yields INCONCLUSIVE and PROVIDER_ERROR")
    void testAdminAccessAllowed() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("admin-1")).thenReturn(adminUser);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(false);
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(0)
                        .riskLevel(RiskLevel.NEGLIGIBLE)
                        .verdict(IocVerdict.SAFE)
                        .riskFactors(Collections.emptyList())
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://benign.com")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "admin-1");
        assertNotNull(response);
        // Fail-safe protection converts unverified SAFE into INCONCLUSIVE
        assertEquals(IocVerdict.INCONCLUSIVE, response.getVerdict());
        assertEquals(IocInvestigationStatus.PROVIDER_ERROR, response.getStatus());
        assertTrue(response.getErrorMessage().contains("PROVIDER_UNAVAILABLE"));
    }

    @Test
    @DisplayName("Missing API key produces INCONCLUSIVE verdict and LOW confidence")
    void testMissingApiKeyProducesInconclusiveAndLowConfidence() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(false);
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(0)
                        .riskLevel(RiskLevel.NEGLIGIBLE)
                        .verdict(IocVerdict.INCONCLUSIVE)
                        .riskFactors(List.of("PROVIDER_UNAVAILABLE: Threat intelligence provider is not configured."))
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://example.com/login")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");
        assertNotNull(response);
        assertEquals(IocVerdict.INCONCLUSIVE, response.getVerdict());
        assertEquals(IocInvestigationStatus.PROVIDER_ERROR, response.getStatus());
        assertTrue(response.getErrorMessage().contains("PROVIDER_UNAVAILABLE"));
        assertNotNull(response.getAiAnalysis());
        assertEquals(0.25, response.getAiAnalysis().getConfidenceScore());
    }

    @Test
    @DisplayName("Provider timeout yields INCONCLUSIVE verdict and PROVIDER_ERROR status")
    void testProviderTimeoutHandling() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(true);
        when(threatIntelligenceService.analyzeUrl(anyString(), any())).thenReturn(
                com.sentinelai.backend.ioc.service.ThreatIntelligenceResult.builder()
                        .provider("urlscan.io")
                        .scanId("scan-timeout")
                        .successful(false)
                        .errorMessage("ProviderTimeoutException: Polling timeout reached after 30 seconds.")
                        .build()
        );
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(0)
                        .riskLevel(RiskLevel.NEGLIGIBLE)
                        .verdict(IocVerdict.SAFE) // engine might return SAFE for empty score, but service must protect
                        .riskFactors(Collections.emptyList())
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://timeout-target.com")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");
        assertNotNull(response);
        assertEquals(IocVerdict.INCONCLUSIVE, response.getVerdict());
        assertEquals(IocInvestigationStatus.PROVIDER_ERROR, response.getStatus());
        assertTrue(response.getErrorMessage().contains("ProviderTimeoutException"));
    }

    @Test
    @DisplayName("HTTP 429 Provider Rate Limit yields INCONCLUSIVE verdict and PROVIDER_ERROR status")
    void testProviderHttp429RateLimitHandling() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(true);
        when(threatIntelligenceService.analyzeUrl(anyString(), any())).thenReturn(
                com.sentinelai.backend.ioc.service.ThreatIntelligenceResult.builder()
                        .provider("urlscan.io")
                        .successful(false)
                        .errorMessage("ProviderRateLimitException: HTTP 429 urlscan.io rate limit exceeded")
                        .build()
        );
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(0)
                        .riskLevel(RiskLevel.NEGLIGIBLE)
                        .verdict(IocVerdict.UNKNOWN)
                        .riskFactors(Collections.emptyList())
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://rate-limited-target.com")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");
        assertNotNull(response);
        assertEquals(IocVerdict.INCONCLUSIVE, response.getVerdict());
        assertEquals(IocInvestigationStatus.PROVIDER_ERROR, response.getStatus());
        assertTrue(response.getErrorMessage().contains("ProviderRateLimitException"));
    }

    @Test
    @DisplayName("Verified clean evidence produces SAFE verdict and COMPLETED status")
    void testVerifiedCleanEvidenceProducesSafe() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(true);

        com.sentinelai.backend.ioc.model.IocNormalizedEvidence cleanEvidence = com.sentinelai.backend.ioc.model.IocNormalizedEvidence.builder()
                .scanId("scan-clean-verified")
                .maliciousScore(0)
                .domain("legit-company.com")
                .httpStatus(200)
                .build();

        when(threatIntelligenceService.analyzeUrl(anyString(), any())).thenReturn(
                com.sentinelai.backend.ioc.service.ThreatIntelligenceResult.builder()
                        .provider("urlscan.io")
                        .scanId("scan-clean-verified")
                        .evidence(cleanEvidence)
                        .successful(true)
                        .build()
        );
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(5)
                        .riskLevel(RiskLevel.NEGLIGIBLE)
                        .verdict(IocVerdict.SAFE)
                        .riskFactors(List.of("No critical threat factors identified during inspection."))
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://legit-company.com")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");
        assertNotNull(response);
        assertEquals(IocVerdict.SAFE, response.getVerdict());
        assertEquals(IocInvestigationStatus.COMPLETED, response.getStatus());
    }

    @Test
    @DisplayName("Active duplicate investigation for the same IOC on the same incident is rejected")
    void testDuplicateInvestigationRejected() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(
                eq("inc-123"), eq("https://duplicate.com/"), anyList()
        )).thenReturn(true);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://duplicate.com")
                .iocType(IocType.URL)
                .build();

        assertThrows(BadRequestException.class, () -> service.createInvestigation(request, "solver-1"));
    }

    @Test
    @DisplayName("AI failure applies fallback gracefully without aborting investigation")
    void testAiFailureFallback() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(false);
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(88)
                        .riskLevel(RiskLevel.CRITICAL)
                        .verdict(IocVerdict.MALICIOUS)
                        .riskFactors(List.of("Known malware distribution domain"))
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(true);
        when(aiService.generateResponse(any(AIPromptContext.class))).thenThrow(new RuntimeException("NVIDIA API connection timeout"));

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://malware-drop.com/payload")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");

        assertNotNull(response);
        assertEquals(IocVerdict.MALICIOUS, response.getVerdict());
        assertNotNull(response.getAiAnalysis());
        assertTrue(response.getAiAnalysis().isFallbackApplied());
        assertFalse(response.getAiAnalysis().getSolverRecommendations().isEmpty());
    }

    @Test
    @DisplayName("Provider failure sets status to PROVIDER_ERROR when no evidence returned")
    void testProviderFailureHandling() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-123")).thenReturn(Optional.of(sampleIncident));
        when(userService.findById("solver-1")).thenReturn(assignedSolver);
        when(investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(anyString(), anyString(), anyList()))
                .thenReturn(false);
        when(investigationRepository.save(any(IocInvestigation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(threatIntelligenceService.isAvailable()).thenReturn(true);
        when(threatIntelligenceService.analyzeUrl(anyString(), any())).thenReturn(
                com.sentinelai.backend.ioc.service.ThreatIntelligenceResult.builder()
                        .provider("urlscan.io")
                        .scanId("scan-err")
                        .successful(false)
                        .errorMessage("HTTP 503 Provider unavailable")
                        .build()
        );
        when(riskAssessmentService.assessRisk(any(), anyString())).thenReturn(
                IocRiskAssessment.builder()
                        .riskScore(0)
                        .riskLevel(RiskLevel.LOW)
                        .verdict(IocVerdict.UNKNOWN)
                        .riskFactors(List.of("No external scan evidence available yet."))
                        .build()
        );
        when(aiService.isAvailable()).thenReturn(false);

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-123")
                .iocValue("https://unreachable-provider.com")
                .iocType(IocType.URL)
                .build();

        IocInvestigationResponse response = service.createInvestigation(request, "solver-1");
        assertNotNull(response);
        assertEquals(IocInvestigationStatus.PROVIDER_ERROR, response.getStatus());
    }

    @Test
    @DisplayName("Non-existent incident throws ResourceNotFoundException (HTTP 404)")
    void testIncidentNotFoundThrows404() {
        when(incidentRepository.findByIdAndDeletedFalse("inc-missing")).thenReturn(Optional.empty());

        CreateIocInvestigationRequest request = CreateIocInvestigationRequest.builder()
                .incidentId("inc-missing")
                .iocValue("https://example.com")
                .iocType(IocType.URL)
                .build();

        assertThrows(com.sentinelai.backend.common.exception.ResourceNotFoundException.class,
                () -> service.createInvestigation(request, "solver-1"));
    }
}
