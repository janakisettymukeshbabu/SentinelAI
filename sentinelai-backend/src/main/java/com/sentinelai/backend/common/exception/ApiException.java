package com.sentinelai.backend.common.exception;

import lombok.Getter;

/**
 * Base class for all business exceptions across every module.
 * Caught centrally by {@code GlobalExceptionHandler} and translated into the
 * standard {@code ApiResponse} error envelope.
 */
@Getter
public abstract class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    protected ApiException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected ApiException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}
