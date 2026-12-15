package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.risk.model.RiskLevel;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class IocRiskEngineImpl implements IocRiskEngine, RiskAssessmentService {

    private static final Set<String> SUSPICIOUS_TLDS = Set.of(
            ".top", ".xyz", ".tk", ".ml", ".cf", ".gq", ".buzz", ".icu", ".work", ".click", ".country", ".kim"
    );

    private static final List<String> PHISHING_KEYWORDS = List.of(
            "login", "verify", "account", "banking", "secure", "update", "signin",
            "password", "authenticate", "wallet", "support", "billing", "recovery", "validation"
    );

    private static final Pattern IPV4_PATTERN = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");

    @Override
    public IocRiskAssessment assessRisk(IocNormalizedEvidence evidence, String iocValue) {
        return evaluate(evidence, iocValue);
    }

    @Override
    public IocRiskAssessment evaluate(IocNormalizedEvidence evidence, String iocValue) {
        if (evidence == null) {
            return IocRiskAssessment.builder()
                    .riskScore(0)
                    .riskLevel(RiskLevel.NEGLIGIBLE)
                    .verdict(IocVerdict.UNKNOWN)
                    .riskFactors(List.of("No external scan evidence available yet."))
                    .build();
        }

        int score = 0;
        List<String> factors = new ArrayList<>();

        // 1. Provider malicious score
        if (evidence.getMaliciousScore() != null) {
            int providerScore = Math.max(0, Math.min(100, evidence.getMaliciousScore()));
            score += providerScore;
            if (providerScore > 0) {
                factors.add(String.format("urlscan.io threat engine assigned a base score of %d/100", providerScore));
            }
        }

        // 2. Categories & Tags checks
        if (evidence.getCategories() != null) {
            for (String cat : evidence.getCategories()) {
                String lower = cat.toLowerCase(Locale.ROOT);
                if (lower.contains("phish") || lower.contains("malware") || lower.contains("scam")) {
                    score += 40;
                    factors.add("Category tagged as hostile: '" + cat + "'");
                }
            }
        }

        if (evidence.getTags() != null) {
            for (String tag : evidence.getTags()) {
                String lower = tag.toLowerCase(Locale.ROOT);
                if (lower.contains("malicious") || lower.contains("phish") || lower.contains("c2")) {
                    score += 35;
                    factors.add("Threat intelligence tag identified: '" + tag + "'");
                }
            }
        }

        // 3. Multi-engine detections
        if (evidence.getEngineVerdicts() != null && !evidence.getEngineVerdicts().isEmpty()) {
            score += Math.min(30, evidence.getEngineVerdicts().size() * 10);
            factors.add("Multiple security engine detections reported (" + evidence.getEngineVerdicts().size() + " engines flagged).");
        }

        // 4. Brand impersonation
        if (evidence.getDetectedBrands() != null && !evidence.getDetectedBrands().isEmpty()) {
            score += 30;
            factors.add("Brand impersonation signal detected: " + String.join(", ", evidence.getDetectedBrands()));
        }

        // 5. URL string & Host heuristics
        if (iocValue != null && !iocValue.isBlank()) {
            String lowerUrl = iocValue.toLowerCase(Locale.ROOT);

            // Extract host if URL
            String host = extractHost(iocValue);
            if (host != null) {
                String lowerHost = host.toLowerCase(Locale.ROOT);

                // Check IP host
                if (IPV4_PATTERN.matcher(lowerHost).matches()) {
                    score += 25;
                    factors.add("Target URL utilizes a raw IP address instead of a domain name.");
                }

                // Check suspicious TLD
                for (String tld : SUSPICIOUS_TLDS) {
                    if (lowerHost.endsWith(tld)) {
                        score += 20;
                        factors.add("Domain uses a high-abuse top-level domain (" + tld + ").");
                        break;
                    }
                }
            }

            // Keyword analysis in URL
            long matchedKeywords = PHISHING_KEYWORDS.stream()
                    .filter(lowerUrl::contains)
                    .count();

            if (matchedKeywords >= 2) {
                score += 25;
                factors.add("Multiple credential-harvesting keywords found in target URL path/query.");
            } else if (matchedKeywords == 1) {
                score += 10;
                factors.add("Suspicious credential-related keyword detected in URL.");
            }
        }

        // 6. Suspicious redirect behavior
        if (evidence.getRedirectCount() != null && evidence.getRedirectCount() > 2) {
            score += 15;
            factors.add("Excessive HTTP redirects observed (" + evidence.getRedirectCount() + " hops).");
        }
        if (evidence.getFinalUrl() != null && iocValue != null) {
            String origHost = extractHost(iocValue);
            String finalHost = extractHost(evidence.getFinalUrl());
            if (origHost != null && finalHost != null && !origHost.equalsIgnoreCase(finalHost)) {
                score += 20;
                factors.add("Cross-domain redirect detected from '" + origHost + "' to '" + finalHost + "'.");
            }
        }

        // 7. Page Title heuristics
        if (evidence.getPageTitle() != null && !evidence.getPageTitle().isBlank()) {
            String lowerTitle = evidence.getPageTitle().toLowerCase(Locale.ROOT);
            for (String kw : PHISHING_KEYWORDS) {
                if (lowerTitle.contains(kw)) {
                    score += 10;
                    factors.add("Page title contains sensitive login/authentication phrase: '" + kw + "'");
                    break;
                }
            }
        }

        // 8. Abnormal contacted domains
        if (evidence.getContactedDomains() != null && evidence.getContactedDomains().size() > 10) {
            score += 15;
            factors.add("High volume of third-party contacted domains (" + evidence.getContactedDomains().size() + " domains).");
        }

        // Bound final score between 0 and 100
        int finalScore = Math.max(0, Math.min(100, score));

        // Determine deterministic verdict
        IocVerdict verdict;
        if (finalScore >= 75 || (evidence.getMaliciousScore() != null && evidence.getMaliciousScore() >= 60)) {
            verdict = IocVerdict.MALICIOUS;
        } else if (finalScore >= 40) {
            verdict = IocVerdict.SUSPICIOUS;
        } else if (hasSufficientCleanEvidence(evidence)) {
            verdict = IocVerdict.SAFE;
        } else {
            verdict = IocVerdict.INCONCLUSIVE;
            factors.add("PROVIDER_UNAVAILABLE: Insufficient external threat intelligence evidence to verify URL as clean or safe.");
        }

        // Determine RiskLevel
        RiskLevel level;
        if (finalScore >= 80) {
            level = RiskLevel.CRITICAL;
        } else if (finalScore >= 60) {
            level = RiskLevel.HIGH;
        } else if (finalScore >= 40) {
            level = RiskLevel.MEDIUM;
        } else if (finalScore >= 20) {
            level = RiskLevel.LOW;
        } else {
            level = RiskLevel.NEGLIGIBLE;
        }

        if (factors.isEmpty()) {
            factors.add("No critical threat factors identified during inspection.");
        }

        return IocRiskAssessment.builder()
                .riskScore(finalScore)
                .riskLevel(level)
                .verdict(verdict)
                .riskFactors(factors)
                .build();
    }

    private boolean hasSufficientCleanEvidence(IocNormalizedEvidence evidence) {
        if (evidence == null) {
            return false;
        }
        boolean hasScanId = evidence.getScanId() != null && !evidence.getScanId().isBlank();
        boolean hasMaliciousScore = evidence.getMaliciousScore() != null;
        boolean hasHttpStatus = evidence.getHttpStatus() != null;
        boolean hasFinishedStatus = "FINISHED".equalsIgnoreCase(evidence.getScanStatus());
        boolean hasProviderVerdicts = evidence.getProviderVerdicts() != null && !evidence.getProviderVerdicts().isEmpty();

        return (hasScanId || hasMaliciousScore || hasHttpStatus || hasFinishedStatus || hasProviderVerdicts);
    }

    private String extractHost(String rawUrl) {
        try {
            URI uri = new URI(rawUrl);
            return uri.getHost();
        } catch (Exception e) {
            return null;
        }
    }
}
