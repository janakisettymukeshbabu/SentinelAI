package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when the scan result is unavailable or expired (HTTP 410 Gone).
 */
public class ProviderResultUnavailableException extends ThreatIntelligenceException {
    public ProviderResultUnavailableException(String message) {
        super(message);
    }
}
