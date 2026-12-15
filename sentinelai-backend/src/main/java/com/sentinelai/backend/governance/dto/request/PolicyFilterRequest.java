package com.sentinelai.backend.governance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/governance/policies}.
 * {@code "all"} is treated as "no filter" for {@code status}, same
 * convention as every other module's filter DTO.
 */
@Getter
@Setter
@Schema(name = "PolicyFilterRequest")
public class PolicyFilterRequest {

    private String status;

    private String category;

    private Boolean overdueOnly;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
