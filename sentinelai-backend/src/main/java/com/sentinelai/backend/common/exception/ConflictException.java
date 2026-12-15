package com.sentinelai.backend.common.exception;

/**
 * Thrown when a request conflicts with the current state of a resource
 * (e.g. duplicate unique field, stale optimistic-lock version). Maps to HTTP 409.
 */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(ErrorCode.CONFLICT, message);
    }
}
