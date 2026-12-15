package com.sentinelai.backend.common.exception;

/**
 * A single field-level validation failure, returned inside the
 * {@code ApiResponse.data} array when a request fails Bean Validation.
 */
public record FieldErrorDetail(String field, String message, Object rejectedValue) {
}
