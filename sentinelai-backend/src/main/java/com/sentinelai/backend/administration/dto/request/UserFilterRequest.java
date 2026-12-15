package com.sentinelai.backend.administration.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/administration/users}.
 * {@code "all"} is treated as "no filter", same convention as every other
 * module's filter DTO.
 */
@Getter
@Setter
@Schema(name = "UserFilterRequest")
public class UserFilterRequest {

    private String role;

    private String status;

    private String department;

    private Boolean mfaEnabled;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
