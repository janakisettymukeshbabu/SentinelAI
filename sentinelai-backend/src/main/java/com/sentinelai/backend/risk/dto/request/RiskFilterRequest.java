package com.sentinelai.backend.risk.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/risks}.
 * {@code "all"} is treated as "no filter", same convention as
 * {@code IncidentFilterRequest}/{@code VulnerabilityFilterRequest} -
 * {@code category}/{@code status}/{@code level} are plain, unvalidated
 * strings for the same reason (the sentinel isn't a real enum member).
 */
@Getter
@Setter
@Schema(name = "RiskFilterRequest")
public class RiskFilterRequest {

    private String category;

    private String status;

    private String level;

    private String owner;

    private String affectedAsset;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
