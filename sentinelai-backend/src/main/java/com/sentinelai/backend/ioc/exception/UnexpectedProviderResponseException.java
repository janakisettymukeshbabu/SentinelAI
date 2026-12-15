package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when the provider returns a malformed response or empty payload.
 */
public class UnexpectedProviderResponseException extends ThreatIntelligenceException {
    public UnexpectedProviderResponseException(String message) {
        super(message);
    }

    public UnexpectedProviderResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
