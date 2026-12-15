package com.sentinelai.backend.compliance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "GapFilterRequest")
public class GapFilterRequest {

    private String framework;

    private String severity;

    private String status;

    private String controlId;

    private String search;

    private Integer page;

    private Integer pageSize;

    private String sortField;

    private String sortDirection;

    public static boolean isBlankOrAll(String value) {
        return value == null || value.isBlank() || "all".equalsIgnoreCase(value);
    }
}
