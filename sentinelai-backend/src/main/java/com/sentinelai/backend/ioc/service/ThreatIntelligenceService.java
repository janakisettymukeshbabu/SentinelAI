package com.sentinelai.backend.ioc.service;

/**
 * Threat Intelligence Abstraction for URL and IOC threat investigations.
 * Decouples controllers and higher-level services from specific external providers (such as urlscan.io).
 */
public interface ThreatIntelligenceService {

    /**
     * Submits a suspicious URL to the threat intelligence provider with default visibility ("private"),
     * monitors completion with bounded exponential backoff, and normalizes the resulting security evidence.
     *
     * @param url suspicious target URL to investigate
     * @return threat intelligence result containing normalized evidence
     */
    ThreatIntelligenceResult analyzeUrl(String url);

    /**
     * Submits a suspicious URL to the threat intelligence provider with explicit visibility,
     * monitors completion with bounded exponential backoff, and normalizes the resulting security evidence.
     *
     * @param url suspicious target URL to investigate
     * @param visibility scan visibility (e.g. "private", "unlisted", "public")
     * @return threat intelligence result containing normalized evidence
     */
    ThreatIntelligenceResult analyzeUrl(String url, String visibility);

    /**
     * Checks if this threat intelligence provider is configured and available.
     *
     * @return true if configured with active credentials
     */
    boolean isAvailable();

    /**
     * Identifies the underlying threat intelligence provider name.
     *
     * @return provider identifier (e.g. "urlscan.io")
     */
    default String providerName() {
        return "urlscan.io";
    }
}
