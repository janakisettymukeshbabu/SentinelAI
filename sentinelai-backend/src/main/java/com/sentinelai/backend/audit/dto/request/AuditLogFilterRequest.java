package com.sentinelai.backend.audit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/audit/logs}.
 * {@code "all"} is treated as "no filter" for {@code result}/{@code severity},
 * same convention as every other module's filter DTO.
 */
@Getter
@Setter
@Schema(name = "AuditLogFilterRequest")
public class AuditLogFilterRequest {

    private String userId;

    private String action;

    private String resource;

    private String result;

    private String severity;

    private String search;

    private Instant dateFrom;

    private Instant dateTo;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
