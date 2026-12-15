package com.sentinelai.backend.common.exception;

/**
 * Thrown when an authenticated caller lacks permission for the requested
 * operation. Maps to HTTP 403.
 */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(ErrorCode.FORBIDDEN, message);
    }
}
