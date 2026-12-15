package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when the external threat intelligence provider is unreachable or returns 5xx errors.
 */
public class ProviderUnavailableException extends ThreatIntelligenceException {
    public ProviderUnavailableException(String message) {
        super(message);
    }

    public ProviderUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
