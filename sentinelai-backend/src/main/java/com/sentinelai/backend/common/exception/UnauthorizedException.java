package com.sentinelai.backend.common.exception;

/**
 * Thrown when a request lacks valid credentials. Maps to HTTP 401.
 * Not thrown anywhere yet - reserved for the Auth module.
 */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(ErrorCode.UNAUTHORIZED, message);
    }
}
