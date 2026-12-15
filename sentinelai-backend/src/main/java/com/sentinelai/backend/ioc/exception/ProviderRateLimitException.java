package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when the provider returns HTTP 429 Too Many Requests.
 */
public class ProviderRateLimitException extends ThreatIntelligenceException {
    public ProviderRateLimitException(String message) {
        super(message);
    }
}
