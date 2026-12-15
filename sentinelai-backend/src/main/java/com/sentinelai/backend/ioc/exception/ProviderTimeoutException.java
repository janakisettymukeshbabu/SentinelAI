package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when scan result polling exceeds configured duration or attempt limits.
 */
public class ProviderTimeoutException extends ThreatIntelligenceException {
    public ProviderTimeoutException(String message) {
        super(message);
    }
}
