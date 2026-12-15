package com.sentinelai.backend.soc.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/soc/events}.
 * {@code "all"} is treated as "no filter", same convention as every other
 * module's filter DTO - {@code severity}/{@code status}/{@code threatType}
 * are plain, unvalidated strings for the same reason (the sentinel isn't a
 * real enum member).
 */
@Getter
@Setter
@Schema(name = "SecurityEventFilterRequest")
public class SecurityEventFilterRequest {

    private String severity;

    private String status;

    private String threatType;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
