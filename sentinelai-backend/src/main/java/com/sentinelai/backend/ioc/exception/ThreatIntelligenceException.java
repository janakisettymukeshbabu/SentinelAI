package com.sentinelai.backend.ioc.exception;

/**
 * Base exception for threat intelligence provider interactions.
 */
public class ThreatIntelligenceException extends RuntimeException {
    public ThreatIntelligenceException(String message) {
        super(message);
    }

    public ThreatIntelligenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
