package com.sentinelai.backend.compliance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/compliance/controls}.
 * {@code "all"} is treated as "no filter", same convention as every other
 * module's filter DTO.
 */
@Getter
@Setter
@Schema(name = "ControlFilterRequest")
public class ControlFilterRequest {

    private String framework;

    private String status;

    private String category;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
