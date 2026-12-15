package com.sentinelai.backend.incident.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.incident.model.IncidentCategory;
import com.sentinelai.backend.incident.model.IncidentPriority;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Every field is optional - {@code null} means "leave unchanged". Status and
 * assignee are deliberately excluded here: they change through
 * {@code PATCH /{id}/status} and {@code PATCH /{id}/assign} respectively, so
 * each transition can carry its own dedicated validation/side effects
 * (timeline entries, resolvedAt/closedAt, mttr computation) without
 * ambiguity about which code path is responsible.
 */
@Getter
@Setter
@Schema(name = "UpdateIncidentRequest")
public class UpdateIncidentRequest {

    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String description;

    @ValidEnum(enumClass = IncidentSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    @ValidEnum(enumClass = IncidentCategory.class, caseSensitive = false, message = "Invalid category")
    private String category;

    @ValidEnum(enumClass = IncidentPriority.class, caseSensitive = false, message = "Invalid priority")
    private String priority;

    private List<String> affectedAssets;

    private List<String> affectedSystems;

    private List<String> tags;

    private Instant dueDate;

    private List<String> iocIndicators;

    private List<String> mitreTechniques;
}
