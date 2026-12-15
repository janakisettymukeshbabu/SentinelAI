package com.sentinelai.backend.common.response;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

/**
 * Single place every controller uses to build {@link ApiResponse} instances.
 * Keeping construction here (instead of {@code new ApiResponse<>(...)} scattered
 * across modules) guarantees the envelope stays identical for every endpoint.
 */
public final class ApiResponseFactory {

    private ApiResponseFactory() {
        // utility class
    }

    // --- 200 OK ---

    public static <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return ResponseEntity.ok(new ApiResponse<>(data, null, true, null));
    }

    public static <T> ResponseEntity<ApiResponse<T>> ok(T data, String message) {
        return ResponseEntity.ok(new ApiResponse<>(data, message, true, null));
    }

    // --- 201 Created ---

    public static <T> ResponseEntity<ApiResponse<T>> created(T data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(data, null, true, null));
    }

    public static <T> ResponseEntity<ApiResponse<T>> created(T data, String message) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(data, message, true, null));
    }

    // --- 204 No Content (represented as success:true, data:null so the frontend's shape still holds) ---

    public static ResponseEntity<ApiResponse<Void>> noContent(String message) {
        return ResponseEntity.ok(new ApiResponse<>(null, message, true, null));
    }

    // --- Paginated lists ---

    public static <T> ResponseEntity<ApiResponse<List<T>>> paged(List<T> content, int page, int pageSize, long total) {
        return ResponseEntity.ok(new ApiResponse<>(content, null, true, PaginationMeta.of(page, pageSize, total)));
    }

    public static <T> ResponseEntity<ApiResponse<List<T>>> paged(List<T> content, int page, int pageSize, long total, String message) {
        return ResponseEntity.ok(new ApiResponse<>(content, message, true, PaginationMeta.of(page, pageSize, total)));
    }

    // --- Errors (typically only used directly in the GlobalExceptionHandler) ---

    public static ResponseEntity<ApiResponse<Void>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiResponse<>(null, message, false, null));
    }

    public static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus status, String message, T data) {
        return ResponseEntity.status(status).body(new ApiResponse<>(data, message, false, null));
    }
}
