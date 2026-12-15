package com.sentinelai.backend.common.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Mirrors the frontend's {@code PaginationParams} in {@code common.types.ts}:
 * <pre>
 * interface PaginationParams {
 *   page: number;
 *   pageSize: number;
 *   total: number;
 * }
 * </pre>
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class PaginationMeta {

    private int page;
    private int pageSize;
    private long total;

    public static PaginationMeta of(int page, int pageSize, long total) {
        return new PaginationMeta(page, pageSize, total);
    }
}
