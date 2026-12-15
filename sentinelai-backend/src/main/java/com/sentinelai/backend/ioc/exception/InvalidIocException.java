package com.sentinelai.backend.ioc.exception;

/**
 * Thrown when an input URL or IOC fails validation (e.g. non-HTTP scheme, malformed syntax).
 */
public class InvalidIocException extends ThreatIntelligenceException {
    public InvalidIocException(String message) {
        super(message);
    }
}
