package com.sentinelai.backend.ioc.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sentinelai.backend.ioc.client.UrlscanClient;
import com.sentinelai.backend.ioc.client.dto.UrlscanResultResponse;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitResponse;
import com.sentinelai.backend.ioc.config.UrlscanProperties;
import com.sentinelai.backend.ioc.exception.InvalidIocException;
import com.sentinelai.backend.ioc.exception.ThreatIntelligenceException;
import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Production implementation of {@link ThreatIntelligenceService} backed by urlscan.io.
 * Safely validates URLs, submits scans with private visibility, polls with bounded backoff,
 * caches successful investigations using Caffeine with 24-hour TTL,
 * and normalizes provider evidence cleanly without exposing vendor API keys or raw internal payloads.
 */
@Service
public class UrlscanThreatIntelligenceService implements ThreatIntelligenceService {

    private static final Logger log = LoggerFactory.getLogger(UrlscanThreatIntelligenceService.class);

    private final UrlscanClient urlscanClient;
    private final UrlscanProperties properties;
    private final Cache<String, ThreatIntelligenceResult> scanCache;

    @org.springframework.beans.factory.annotation.Autowired
    public UrlscanThreatIntelligenceService(UrlscanClient urlscanClient, UrlscanProperties properties) {
        this.urlscanClient = urlscanClient;
        this.properties = properties != null ? properties : new UrlscanProperties();

        if (this.properties.isCacheEnabled()) {
            this.scanCache = Caffeine.newBuilder()
                    .expireAfterWrite(Duration.ofHours(Math.max(1, this.properties.getCacheTtlHours())))
                    .maximumSize(Math.max(10, this.properties.getCacheMaximumSize()))
                    .build();
        } else {
            this.scanCache = null;
        }
    }

    public UrlscanThreatIntelligenceService(UrlscanClient urlscanClient) {
        this(urlscanClient, new UrlscanProperties());
    }

    @Override
    public boolean isAvailable() {
        return urlscanClient.isConfigured();
    }

    @Override
    public ThreatIntelligenceResult analyzeUrl(String url) {
        return analyzeUrl(url, "private");
    }

    @Override
    public ThreatIntelligenceResult analyzeUrl(String url, String visibility) {
        String effectiveVisibility = (visibility != null && !visibility.isBlank()) ? visibility : "private";

        String cacheKey = computeCacheKey(url);
        if (scanCache != null) {
            ThreatIntelligenceResult cached = scanCache.getIfPresent(cacheKey);
            if (cached != null && cached.isSuccessful() && cached.getEvidence() != null) {
                String safeHost = extractHostSafe(url);
                log.info("Threat intelligence cache hit for target host '{}' (key: {}...)", safeHost, cacheKey.substring(0, Math.min(8, cacheKey.length())));
                return cached;
            }
        }

        String safeHost = extractHostSafe(url);
        log.info("Initiating urlscan.io threat intelligence analysis for host '{}' (visibility: {})", safeHost, effectiveVisibility);

        String scanId = null;
        try {
            validateUrl(url);

            // 1. Submit scan request to urlscan.io (never directly connecting to the suspicious URL from backend)
            UrlscanSubmitResponse submitResponse = urlscanClient.submitScan(url, effectiveVisibility);
            scanId = submitResponse.getUuid();

            // 2. Poll result endpoint with bounded exponential backoff
            UrlscanResultResponse scanResult = urlscanClient.pollScanResult(scanId);

            // 3. Normalize returned evidence in a null-safe manner
            IocNormalizedEvidence evidence = normalizeEvidence(url, scanId, scanResult);

            String reportUrl = (scanResult.getTask() != null) ? scanResult.getTask().getReportURL() : null;
            String screenshotUrl = (scanResult.getTask() != null) ? scanResult.getTask().getScreenshotURL() : null;
            boolean screenshotAvailable = screenshotUrl != null && !screenshotUrl.isBlank();

            String pageTitle = null;
            String finalUrl = url;
            Integer httpStatus = null;
            if (scanResult.getPage() != null) {
                pageTitle = scanResult.getPage().getTitle();
                if (scanResult.getPage().getUrl() != null && !scanResult.getPage().getUrl().isBlank()) {
                    finalUrl = scanResult.getPage().getUrl();
                }
                httpStatus = scanResult.getPage().getStatus();
            }

            List<String> contactedDomains = (scanResult.getLists() != null && scanResult.getLists().getDomains() != null)
                    ? scanResult.getLists().getDomains()
                    : Collections.emptyList();

            List<String> contactedIps = (scanResult.getLists() != null && scanResult.getLists().getIps() != null)
                    ? scanResult.getLists().getIps()
                    : Collections.emptyList();

            Integer redirectCount = null;
            if (evidence != null && evidence.getRedirectCount() != null) {
                redirectCount = evidence.getRedirectCount();
            }

            ThreatIntelligenceResult result = ThreatIntelligenceResult.builder()
                    .provider("urlscan.io")
                    .scanId(scanId)
                    .submittedUrl(url)
                    .pageTitle(pageTitle)
                    .finalUrl(finalUrl)
                    .redirectCount(redirectCount)
                    .contactedDomains(contactedDomains)
                    .contactedIps(contactedIps)
                    .httpStatus(httpStatus)
                    .screenshotAvailable(screenshotAvailable)
                    .screenshotUrl(screenshotUrl)
                    .reportUrl(reportUrl)
                    .evidence(evidence)
                    .successful(true)
                    .build();

            // Only cache successful investigations with evidence
            if (scanCache != null && result.isSuccessful() && result.getEvidence() != null) {
                scanCache.put(cacheKey, result);
            }

            return result;

        } catch (ThreatIntelligenceException e) {
            log.warn("urlscan.io threat intelligence analysis encounter: {}", e.getMessage());
            return ThreatIntelligenceResult.builder()
                    .provider("urlscan.io")
                    .scanId(scanId)
                    .submittedUrl(url)
                    .successful(false)
                    .errorMessage(e.getMessage())
                    .build();
        } catch (Exception e) {
            log.warn("Unexpected failure during urlscan.io analysis: {}", e.getMessage());
            return ThreatIntelligenceResult.builder()
                    .provider("urlscan.io")
                    .scanId(scanId)
                    .submittedUrl(url)
                    .successful(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    private String computeCacheKey(String rawUrl) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawUrl.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(rawUrl.trim().hashCode());
        }
    }

    private String extractHostSafe(String rawUrl) {
        try {
            URI uri = URI.create(rawUrl.trim());
            return uri.getHost() != null ? uri.getHost() : "target-host";
        } catch (Exception e) {
            return "target-host";
        }
    }

    private void validateUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new InvalidIocException("URL cannot be null or empty.");
        }

        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new InvalidIocException("Invalid target URL scheme '" + scheme + "': only HTTP and HTTPS are permitted for scanning.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new InvalidIocException("Target URL does not contain a valid host.");
            }
        } catch (IllegalArgumentException e) {
            throw new InvalidIocException("Malformed target URL: " + e.getMessage());
        }
    }

    private IocNormalizedEvidence normalizeEvidence(String submittedUrl, String scanId, UrlscanResultResponse response) {
        if (response == null) {
            return null;
        }

        IocNormalizedEvidence.IocNormalizedEvidenceBuilder builder = IocNormalizedEvidence.builder()
                .iocType("URL")
                .submittedUrl(submittedUrl)
                .scanId(scanId);

        if (response.getPage() != null) {
            UrlscanResultResponse.Page p = response.getPage();
            builder.domain(p.getDomain())
                    .finalUrl(p.getUrl() != null ? p.getUrl() : submittedUrl)
                    .ipAddress(p.getIp())
                    .ipCountry(p.getCountry())
                    .country(p.getCountry())
                    .asn(p.getAsn())
                    .asnName(p.getAsnname())
                    .server(p.getServer())
                    .pageTitle(p.getTitle())
                    .tlsIssuer(p.getTlsIssuer())
                    .tlsInformation(p.getTlsIssuer())
                    .httpStatus(p.getStatus());
        }

        if (response.getLists() != null) {
            if (response.getLists().getDomains() != null) {
                builder.contactedDomains(response.getLists().getDomains());
            }
            if (response.getLists().getIps() != null) {
                builder.contactedIps(response.getLists().getIps());
            }
        }

        if (response.getTask() != null) {
            builder.screenshotAvailable(response.getTask().getScreenshotURL() != null && !response.getTask().getScreenshotURL().isBlank());
            builder.scanStatus("FINISHED");
        }

        List<String> providerVerdictsList = new ArrayList<>();
        if (response.getVerdicts() != null) {
            if (response.getVerdicts().getOverall() != null) {
                UrlscanResultResponse.VerdictSection overall = response.getVerdicts().getOverall();
                builder.maliciousScore(overall.getScore())
                        .categories(overall.getCategories() != null ? overall.getCategories() : Collections.emptyList())
                        .detectedBrands(overall.getBrands() != null ? overall.getBrands() : Collections.emptyList())
                        .tags(overall.getTags() != null ? overall.getTags() : Collections.emptyList());

                if (Boolean.TRUE.equals(overall.getMalicious())) {
                    providerVerdictsList.add("MALICIOUS (overall score: " + overall.getScore() + ")");
                } else if (overall.getScore() != null && overall.getScore() > 0) {
                    providerVerdictsList.add("SUSPICIOUS (score: " + overall.getScore() + ")");
                } else {
                    providerVerdictsList.add("CLEAN / SAFE");
                }
            } else if (response.getVerdicts().getUrlscan() != null) {
                UrlscanResultResponse.VerdictSection us = response.getVerdicts().getUrlscan();
                builder.maliciousScore(us.getScore())
                        .categories(us.getCategories())
                        .detectedBrands(us.getBrands())
                        .tags(us.getTags());

                if (Boolean.TRUE.equals(us.getMalicious())) {
                    providerVerdictsList.add("MALICIOUS (urlscan score: " + us.getScore() + ")");
                }
            }

            if (response.getVerdicts().getEngines() != null && response.getVerdicts().getEngines().getVerdicts() != null) {
                builder.engineVerdicts(response.getVerdicts().getEngines().getVerdicts());
            }
        }
        builder.providerVerdicts(providerVerdictsList);

        return builder.build();
    }
}
