package com.sentinelai.backend.common.exception;

/**
 * Thrown for malformed or semantically invalid requests that Bean Validation
 * doesn't already cover (e.g. cross-field business rules). Maps to HTTP 400.
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(ErrorCode.BAD_REQUEST, message);
    }
}
