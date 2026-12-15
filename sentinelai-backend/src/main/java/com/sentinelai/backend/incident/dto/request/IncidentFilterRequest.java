package com.sentinelai.backend.incident.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Bound from {@code @RequestParam}s on {@code GET /api/v1/incidents}
 * (see {@code IncidentController.search}). {@code "all"} is treated as
 * "no filter", matching the frontend's own select-box convention (e.g.
 * {@code params.status !== 'all'} in {@code incident.service.ts}) - this is
 * why {@code severity}/{@code status}/{@code category} are plain, unvalidated
 * strings here rather than {@code @ValidEnum}: {@code "all"} is a legitimate
 * value that isn't a real enum member. {@code IncidentServiceImpl} treats
 * blank/{@code "all"} as "no filter" and rejects any other invalid value with
 * a {@code BadRequestException}, then delegates to
 * {@code IncidentRepositoryCustom.search} with typed enum values, keeping the
 * repository layer free of any DTO dependency.
 */
@Getter
@Setter
@Schema(name = "IncidentFilterRequest")
public class IncidentFilterRequest {

    private String severity;

    private String status;

    private String category;

    private String assignee;

    private Boolean assigned;

    private String reporterId;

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

