package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.provider.AIPromptContext;
import com.sentinelai.backend.ai.provider.AIService;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.TimelineEvent;
import com.sentinelai.backend.incident.model.TimelineEventType;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.ioc.client.UrlscanClient;
import com.sentinelai.backend.ioc.client.dto.UrlscanResultResponse;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitResponse;
import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.mapper.IocInvestigationMapper;
import com.sentinelai.backend.ioc.model.IocAiAnalysis;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import com.sentinelai.backend.ioc.model.IocInvestigationStatus;
import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import com.sentinelai.backend.ioc.model.IocType;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.ioc.repository.IocInvestigationRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IocInvestigationServiceImpl implements IocInvestigationService {

    private static final Logger log = LoggerFactory.getLogger(IocInvestigationServiceImpl.class);

    private final IocInvestigationRepository investigationRepository;
    private final IncidentRepository incidentRepository;
    private final UserService userService;
    private final IocUrlValidator urlValidator;
    private final ThreatIntelligenceService threatIntelligenceService;
    private final RiskAssessmentService riskAssessmentService;
    private final AIService aiService;
    private final IocInvestigationMapper mapper;

    @Override
    @Auditable(action = "IOC_INVESTIGATION_STARTED", entityType = "IocInvestigation")
    public IocInvestigationResponse createInvestigation(CreateIocInvestigationRequest request, String actorId) {
        log.info("Initiating IOC investigation for incident {} by user {}", request.getIncidentId(), actorId);

        // 1. Authorize actor access to the incident
        Incident incident = incidentRepository.findByIdAndDeletedFalse(request.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + request.getIncidentId()));

        User actor = userService.findById(actorId);
        authorizeInvestigationAccess(incident, actor);

        // 2. Validate IOC type and normalize IOC value
        IocType iocType = request.getIocType() != null ? request.getIocType() : IocType.URL;

        String rawValue = request.getIocValue();
        if (rawValue == null || rawValue.isBlank()) {
            throw new BadRequestException("IOC value is required.");
        }

        String normalizedIocValue = urlValidator.validateAndNormalize(iocType, rawValue);

        // 3. Prevent simultaneous duplicate active investigations for the same IOC on the same incident
        boolean activeExists = investigationRepository.existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(
                incident.getId(),
                normalizedIocValue,
                List.of(IocInvestigationStatus.PENDING, IocInvestigationStatus.SCANNING, IocInvestigationStatus.ANALYZING)
        );
        if (activeExists) {
            throw new BadRequestException("An investigation is already in progress for this IOC on this incident.");
        }

        // 4. Instantiate and save initial investigation record
        IocInvestigation investigation = IocInvestigation.builder()
                .investigationId(UUID.randomUUID().toString())
                .incidentId(incident.getId())
                .submittedByUserId(actorId)
                .iocType(iocType)
                .iocValue(rawValue)
                .normalizedIocValue(normalizedIocValue)
                .provider(iocType == IocType.HASH ? "internal-threat-engine" : "urlscan.io")
                .status(IocInvestigationStatus.PENDING)
                .verdict(IocVerdict.UNKNOWN)
                .solverNotes(request.getSolverNotes())
                .submittedAt(Instant.now())
                .build();

        investigation = investigationRepository.save(investigation);

        // 5. Execute Scan Workflow via ThreatIntelligenceService
        IocNormalizedEvidence evidence = null;
        String providerScanId = null;
        String reportUrl = null;
        String screenshotUrl = null;
        boolean providerSuccess = true;

        if (iocType == IocType.HASH) {
            investigation.setStatus(IocInvestigationStatus.ANALYZING);
            providerScanId = "hash-" + UUID.randomUUID().toString().substring(0, 8);
            evidence = buildHashEvidence(normalizedIocValue);
            if (evidence.getMaliciousScore() == null || evidence.getMaliciousScore() == 0) {
                providerSuccess = false;
                investigation.setErrorMessage("PROVIDER_UNAVAILABLE: urlscan.io does not scan binary file hashes. Hash not found in local malicious signature feed.");
            }
        } else if (threatIntelligenceService.isAvailable()) {
            investigation.setStatus(IocInvestigationStatus.SCANNING);
            investigationRepository.save(investigation);

            String scanTarget = switch (iocType) {
                case DOMAIN -> "https://" + normalizedIocValue;
                case IP -> "http://" + normalizedIocValue;
                default -> normalizedIocValue;
            };

            ThreatIntelligenceResult scanResult = threatIntelligenceService.analyzeUrl(scanTarget, request.getVisibility());
            providerScanId = scanResult.getScanId();
            reportUrl = scanResult.getReportUrl();
            screenshotUrl = scanResult.getScreenshotUrl();
            evidence = scanResult.getEvidence();

            if (!scanResult.isSuccessful()) {
                providerSuccess = false;
                String errMsg = scanResult.getErrorMessage() != null ? scanResult.getErrorMessage() : "PROVIDER_ERROR: Unknown failure communicating with provider.";
                investigation.setErrorMessage(errMsg);
                log.warn("Threat intelligence provider returned error: {}", errMsg);
                if (evidence == null) {
                    evidence = buildBasicEvidenceFromTarget(normalizedIocValue, iocType);
                }
            }
        } else {
            log.warn("Threat intelligence external scan skipped (provider not configured or unavailable)");
            providerSuccess = false;
            investigation.setErrorMessage("PROVIDER_UNAVAILABLE: Threat intelligence provider is not configured or API key is missing.");
            evidence = buildBasicEvidenceFromTarget(normalizedIocValue, iocType);
        }

        investigation.setProviderScanId(providerScanId);
        investigation.setUrlscanUuid(providerScanId);
        investigation.setUrlscanReportUrl(reportUrl);
        investigation.setUrlscanScreenshotUrl(screenshotUrl);
        investigation.setNormalizedEvidence(evidence);

        // 6. Deterministic Risk Engine evaluation
        investigation.setStatus(IocInvestigationStatus.ANALYZING);
        investigationRepository.save(investigation);

        IocRiskAssessment assessment = riskAssessmentService.assessRisk(evidence, normalizedIocValue);

        // Fail-safe protection: Never allow a SAFE verdict when external threat intelligence failed or was unavailable
        if (!providerSuccess) {
            if (assessment.getVerdict() == IocVerdict.SAFE || assessment.getVerdict() == IocVerdict.UNKNOWN) {
                List<String> adjustedFactors = new ArrayList<>(assessment.getRiskFactors());
                String providerNotice = investigation.getErrorMessage() != null ? investigation.getErrorMessage() : "PROVIDER_UNAVAILABLE";
                if (!adjustedFactors.contains(providerNotice)) {
                    adjustedFactors.add(0, providerNotice);
                }
                assessment = IocRiskAssessment.builder()
                        .riskScore(assessment.getRiskScore())
                        .riskLevel(assessment.getRiskLevel())
                        .verdict(IocVerdict.INCONCLUSIVE)
                        .riskFactors(adjustedFactors)
                        .build();
            }
        }

        investigation.setRiskScore(assessment.getRiskScore());
        investigation.setRiskLevel(assessment.getRiskLevel());
        investigation.setVerdict(assessment.getVerdict());
        investigation.setRiskFactors(assessment.getRiskFactors());

        // 7. AI Analysis Seam (NVIDIA AI integration)
        IocAiAnalysis aiAnalysis = generateAiThreatAnalysis(normalizedIocValue, assessment, evidence, providerSuccess);
        investigation.setAiAnalysis(aiAnalysis);

        // 8. Finalize investigation status
        if (!providerSuccess) {
            investigation.setStatus(IocInvestigationStatus.PROVIDER_ERROR);
        } else {
            investigation.setStatus(IocInvestigationStatus.COMPLETED);
        }
        investigation.setCompletedAt(Instant.now());
        IocInvestigation savedInvestigation = investigationRepository.save(investigation);

        // 9. Attach non-destructively to Incident timeline and IOC indicators
        attachToIncident(incident, savedInvestigation, actor);

        log.info("IOC investigation {} completed with status {} and verdict {}",
                savedInvestigation.getInvestigationId(), savedInvestigation.getStatus(), savedInvestigation.getVerdict());
        return mapper.toResponse(savedInvestigation);
    }

    @Override
    @Auditable(action = "IOC_INVESTIGATION_REVIEWED", entityType = "IocInvestigation")
    public IocInvestigationResponse getInvestigationById(String id, String actorId) {
        IocInvestigation investigation = investigationRepository.findByInvestigationIdAndDeletedFalse(id)
                .or(() -> investigationRepository.findByIdAndDeletedFalse(id))
                .orElseThrow(() -> new ResourceNotFoundException("IOC Investigation not found with id: " + id));

        Incident incident = incidentRepository.findByIdAndDeletedFalse(investigation.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Associated incident not found: " + investigation.getIncidentId()));

        User actor = userService.findById(actorId);
        authorizeInvestigationAccess(incident, actor);

        return mapper.toResponse(investigation);
    }

    @Override
    public List<IocInvestigationResponse> getInvestigationsByIncidentId(String incidentId, String actorId) {
        Incident incident = incidentRepository.findByIdAndDeletedFalse(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));

        User actor = userService.findById(actorId);
        authorizeInvestigationAccess(incident, actor);

        List<IocInvestigation> investigations = investigationRepository.findByIncidentIdAndDeletedFalseOrderByCreatedAtDesc(incidentId);
        return mapper.toResponseList(investigations);
    }

    // --- Authorization Helper ---

    private void authorizeInvestigationAccess(Incident incident, User actor) {
        UserRole role = actor.getRole();

        if (role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN) {
            return;
        }

        if (role == UserRole.ISSUE_SOLVER || role == UserRole.SECURITY_ANALYST || role == UserRole.SOC_ANALYST) {
            if (!actor.getId().equals(incident.getAssigneeId())) {
                throw new ForbiddenException("Access denied: You can only investigate incidents assigned to you.");
            }
            return;
        }

        throw new ForbiddenException("Access denied: Your role does not permit conducting or viewing IOC investigations.");
    }

    // --- Threat Analysis & AI Integration Seam ---

    private IocAiAnalysis generateAiThreatAnalysis(String iocValue, IocRiskAssessment assessment, IocNormalizedEvidence evidence, boolean providerSuccess) {
        if (!aiService.isAvailable()) {
            return buildFallbackAiAnalysis(assessment, "AI service not available or not configured.", providerSuccess);
        }

        try {
            String prompt = buildPromptForAi(iocValue, assessment, evidence);
            AIPromptContext context = new AIPromptContext(
                    prompt,
                    Collections.emptyList(),
                    "Deterministic verdict: " + assessment.getVerdict() + " with risk score " + assessment.getRiskScore() + "/100."
            );

            String aiResponse = aiService.generateResponse(context);

            return parseAiResponse(aiResponse, assessment, providerSuccess);

        } catch (Exception e) {
            log.warn("NVIDIA AI threat analysis call failed: {}", e.getMessage());
            return buildFallbackAiAnalysis(assessment, e.getMessage(), providerSuccess);
        }
    }

    private String buildPromptForAi(String iocValue, IocRiskAssessment assessment, IocNormalizedEvidence evidence) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an advanced cybersecurity analyst inspecting a suspicious indicator of compromise.\n");
        sb.append("Analyze the following threat-intelligence evidence strictly without fabricating information:\n");
        sb.append("Target IOC: ").append(iocValue).append("\n");
        sb.append("Authoritative Deterministic Risk: ").append(assessment.getRiskLevel()).append(" (Score: ").append(assessment.getRiskScore()).append("/100)\n");
        sb.append("Deterministic Verdict: ").append(assessment.getVerdict()).append("\n");
        sb.append("Observed Factors: ").append(String.join("; ", assessment.getRiskFactors())).append("\n");

        if (evidence != null) {
            sb.append("Domain: ").append(evidence.getDomain() != null ? evidence.getDomain() : "N/A").append("\n");
            sb.append("Final URL: ").append(evidence.getFinalUrl() != null ? evidence.getFinalUrl() : "N/A").append("\n");
            sb.append("IP Address: ").append(evidence.getIpAddress() != null ? evidence.getIpAddress() : "N/A").append("\n");
            sb.append("Page Title: ").append(evidence.getPageTitle() != null ? evidence.getPageTitle() : "N/A").append("\n");
            sb.append("ASN: ").append(evidence.getAsn() != null ? evidence.getAsn() : "N/A").append("\n");
            if (evidence.getDetectedBrands() != null && !evidence.getDetectedBrands().isEmpty()) {
                sb.append("Detected Impersonated Brands: ").append(String.join(", ", evidence.getDetectedBrands())).append("\n");
            }
        }

        sb.append("\nPlease format your response with the following sections:\n");
        sb.append("1. Likely Threat Type: (e.g. Credential Harvesting, Brand Impersonation, Malware Dropper, or Benign)\n");
        sb.append("2. Security Risk Explanation: (concise 1-2 sentences explaining why this indicator poses risk)\n");
        sb.append("3. Important Indicators: (bulleted list of specific signals)\n");
        sb.append("4. Why Suspicious: (analysis of the URL/host structure and behavior)\n");
        sb.append("5. Recommended Investigation Actions: (steps for the issue solver to verify scope)\n");
        sb.append("6. Recommended Containment Actions: (firewall, DNS, credential reset actions)\n");
        sb.append("Rules: Deterministic backend risk is authoritative. Do not invent information.");
        return sb.toString();
    }

    private IocAiAnalysis parseAiResponse(String aiResponse, IocRiskAssessment assessment, boolean providerSuccess) {
        if (aiResponse == null || aiResponse.isBlank()) {
            return buildFallbackAiAnalysis(assessment, "Empty response received from AI service", providerSuccess);
        }

        String threatType = "Phishing / Suspicious Activity";
        String riskExplanation = aiResponse;
        List<String> indicators = new ArrayList<>(assessment.getRiskFactors());
        List<String> investigationActions = new ArrayList<>(generateSolverRecommendations(assessment));
        List<String> containmentActions = new ArrayList<>(generateContainmentRecommendations(assessment));

        double confidence = !providerSuccess ? 0.25 : (assessment.getRiskScore() >= 50 ? 0.92 : 0.85);

        return IocAiAnalysis.builder()
                .threatSummary(aiResponse)
                .aiAssessment(aiResponse)
                .aiThreatType(threatType)
                .aiRiskExplanation(riskExplanation)
                .aiIndicators(indicators)
                .phishingIndicators(indicators)
                .solverRecommendations(investigationActions)
                .aiRecommendedInvestigationActions(investigationActions)
                .aiRecommendedContainmentActions(containmentActions)
                .confidenceScore(confidence)
                .modelUsed(aiService.providerName())
                .fallbackApplied(false)
                .aiAvailable(true)
                .build();
    }

    private IocAiAnalysis buildFallbackAiAnalysis(IocRiskAssessment assessment, String reason, boolean providerSuccess) {
        String summary = "AI assessment unavailable.";
        double confidence = !providerSuccess ? 0.25 : 0.80;
        return IocAiAnalysis.builder()
                .threatSummary(summary)
                .aiAssessment(summary)
                .aiThreatType(assessment.getVerdict() == IocVerdict.MALICIOUS ? "Phishing / Malicious Site" : "Suspicious URL")
                .aiRiskExplanation("Automated deterministic verdict: " + assessment.getVerdict() + " (" + assessment.getRiskScore() + "/100).")
                .aiIndicators(assessment.getRiskFactors())
                .phishingIndicators(assessment.getRiskFactors())
                .solverRecommendations(generateSolverRecommendations(assessment))
                .aiRecommendedInvestigationActions(generateSolverRecommendations(assessment))
                .aiRecommendedContainmentActions(generateContainmentRecommendations(assessment))
                .confidenceScore(confidence)
                .modelUsed("deterministic-fallback")
                .fallbackApplied(true)
                .aiAvailable(false)
                .aiErrorMessage(reason)
                .build();
    }

    private List<String> generateContainmentRecommendations(IocRiskAssessment assessment) {
        if (assessment.getVerdict() == IocVerdict.MALICIOUS) {
            return List.of(
                    "Block target host/IP on corporate firewall and DNS sinkhole.",
                    "Revoke active sessions and enforce MFA reset for affected accounts.",
                    "Isolate endpoints that connected to the destination URL."
            );
        } else if (assessment.getVerdict() == IocVerdict.SUSPICIOUS) {
            return List.of(
                    "Temporarily restrict external HTTP access to domain.",
                    "Quarantine email message in secure messaging gateway."
            );
        } else if (assessment.getVerdict() == IocVerdict.SAFE) {
            return List.of("No immediate containment required for safe indicators.");
        } else {
            return List.of("Treat URL with caution; automated threat intelligence could not confirm safe status.");
        }
    }

    private List<String> generateSolverRecommendations(IocRiskAssessment assessment) {
        if (assessment.getVerdict() == IocVerdict.MALICIOUS) {
            return List.of(
                    "Block domain/IP at corporate DNS and firewall perimeter.",
                    "Verify if any employee submitted credentials and trigger immediate password resets.",
                    "Search corporate email gateway logs to identify other recipients of this link."
            );
        } else if (assessment.getVerdict() == IocVerdict.SUSPICIOUS) {
            return List.of(
                    "Quarantine related emails pending further sandbox evaluation.",
                    "Advise reporting user to avoid interacting with the link.",
                    "Monitor perimeter egress logs for repeated connection attempts."
            );
        } else if (assessment.getVerdict() == IocVerdict.SAFE) {
            return List.of(
                    "Confirm correspondence legitimacy with the sender via an out-of-band channel.",
                    "No immediate domain blocking required."
            );
        } else {
            return List.of(
                    "Manual verification required: Threat intelligence was unavailable or inconclusive.",
                    "Do not click or navigate to the URL directly."
            );
        }
    }

    // --- Evidence Normalization ---

    private IocNormalizedEvidence normalizeUrlscanResult(UrlscanResultResponse response) {
        if (response == null) {
            return null;
        }

        IocNormalizedEvidence.IocNormalizedEvidenceBuilder builder = IocNormalizedEvidence.builder();

        if (response.getPage() != null) {
            UrlscanResultResponse.Page p = response.getPage();
            builder.domain(p.getDomain())
                    .ipAddress(p.getIp())
                    .ipCountry(p.getCountry())
                    .asn(p.getAsn())
                    .asnName(p.getAsnname())
                    .server(p.getServer())
                    .pageTitle(p.getTitle())
                    .tlsIssuer(p.getTlsIssuer())
                    .httpStatus(p.getStatus());
        }

        if (response.getVerdicts() != null) {
            if (response.getVerdicts().getOverall() != null) {
                UrlscanResultResponse.VerdictSection overall = response.getVerdicts().getOverall();
                builder.maliciousScore(overall.getScore())
                        .categories(overall.getCategories() != null ? overall.getCategories() : Collections.emptyList())
                        .detectedBrands(overall.getBrands() != null ? overall.getBrands() : Collections.emptyList())
                        .tags(overall.getTags() != null ? overall.getTags() : Collections.emptyList());
            } else if (response.getVerdicts().getUrlscan() != null) {
                UrlscanResultResponse.VerdictSection us = response.getVerdicts().getUrlscan();
                builder.maliciousScore(us.getScore())
                        .categories(us.getCategories())
                        .detectedBrands(us.getBrands())
                        .tags(us.getTags());
            }
        }

        return builder.build();
    }

    private static final Set<String> KNOWN_MALICIOUS_HASHES = Set.of(
            // EICAR standard test antivirus string SHA-256 / MD5
            "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
            "44d88612fea8a8f36de82e1278abb02f",
            "3395856ce81f2b7382dee72602f798b642f14140"
    );

    private IocNormalizedEvidence buildHashEvidence(String hash) {
        String hashLower = hash.toLowerCase(Locale.ROOT);
        boolean isKnownMalicious = KNOWN_MALICIOUS_HASHES.contains(hashLower);
        return IocNormalizedEvidence.builder()
                .maliciousScore(isKnownMalicious ? 95 : 0)
                .categories(isKnownMalicious ? List.of("malware", "trojan") : Collections.emptyList())
                .tags(isKnownMalicious ? List.of("malicious-hash", "signature-match") : Collections.emptyList())
                .build();
    }

    private IocNormalizedEvidence buildBasicEvidenceFromTarget(String iocValue, IocType type) {
        IocNormalizedEvidence.IocNormalizedEvidenceBuilder builder = IocNormalizedEvidence.builder();
        if (type == IocType.URL) {
            try {
                URI uri = new URI(iocValue);
                builder.domain(uri.getHost());
            } catch (Exception ignored) {
            }
        } else if (type == IocType.DOMAIN) {
            builder.domain(iocValue);
        } else if (type == IocType.IP) {
            builder.ipAddress(iocValue);
        }
        return builder.build();
    }

    // --- Non-destructive Incident attachment ---

    private void attachToIncident(Incident incident, IocInvestigation investigation, User actor) {
        try {
            // Append indicator to incident IOC list if not already present
            if (investigation.getIocValue() != null) {
                if (incident.getIocIndicators() == null) {
                    incident.setIocIndicators(new ArrayList<>());
                }
                if (!incident.getIocIndicators().contains(investigation.getIocValue())) {
                    incident.getIocIndicators().add(investigation.getIocValue());
                }
            }

            // Append timeline event
            if (incident.getTimeline() == null) {
                incident.setTimeline(new ArrayList<>());
            }

            TimelineEventType eventType = investigation.getVerdict() == IocVerdict.MALICIOUS
                    ? TimelineEventType.WARNING
                    : TimelineEventType.INFO;

            String actorName = actor.getName() != null && !actor.getName().isBlank()
                    ? actor.getName()
                    : actor.getEmail();

            TimelineEvent event = TimelineEvent.builder()
                    .id(UUID.randomUUID().toString())
                    .timestamp(Instant.now())
                    .title("IOC Investigation Completed")
                    .description("Investigated " + investigation.getIocValue() + " - Verdict: "
                            + investigation.getVerdict() + ", Risk Score: " + investigation.getRiskScore() + "/100 ("
                            + investigation.getRiskLevel() + ")")
                    .type(eventType)
                    .user(actorName)
                    .build();

            incident.getTimeline().add(event);
            incidentRepository.save(incident);
        } catch (Exception e) {
            log.error("Failed to attach investigation result to incident timeline: {}", e.getMessage(), e);
        }
    }
}
