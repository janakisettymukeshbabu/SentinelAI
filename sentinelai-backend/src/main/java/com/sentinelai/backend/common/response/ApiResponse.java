package com.sentinelai.backend.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Standard response envelope for every REST endpoint.
 *
 * <p>Mirrors the frontend contract exactly (see {@code src/types/common.types.ts}):
 * <pre>
 * interface ApiResponse&lt;T&gt; {
 *   data: T;
 *   message?: string;
 *   success: boolean;
 *   pagination?: PaginationParams;
 * }
 * </pre>
 * Build instances via {@link ApiResponseFactory} rather than the constructors
 * directly, so every module produces a consistent shape.</p>
 *
 * @param <T> the payload type
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private T data;
    private String message;
    private boolean success;
    private PaginationMeta pagination;
}
