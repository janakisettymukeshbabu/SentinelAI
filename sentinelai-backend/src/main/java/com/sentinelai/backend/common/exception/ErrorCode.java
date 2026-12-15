package com.sentinelai.backend.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Stable, machine-readable error codes. Feature modules should prefer throwing
 * one of the existing {@link ApiException} subclasses with a code from here
 * rather than inventing ad-hoc strings, so the frontend can eventually branch
 * on {@code code} instead of parsing {@code message}.
 */
public enum ErrorCode {

    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    BAD_REQUEST(HttpStatus.BAD_REQUEST),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT),
    CONFLICT(HttpStatus.CONFLICT),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
