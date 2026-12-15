package com.sentinelai.backend.incident.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.incident.model.IncidentCategory;
import com.sentinelai.backend.incident.model.IncidentPriority;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Note: {@code status} is not settable here - every new incident starts as
 * {@code OPEN} (matching the frontend mock's own {@code createIncident}
 * behavior), and {@code reporter} is derived from the authenticated caller,
 * never taken from the request body.
 */
@Getter
@Setter
@Schema(name = "CreateIncidentRequest")
public class CreateIncidentRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Severity is required")
    @ValidEnum(enumClass = IncidentSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    @NotBlank(message = "Category is required")
    @ValidEnum(enumClass = IncidentCategory.class, caseSensitive = false, message = "Invalid category")
    private String category;

    /** Optional - defaulted from severity by {@code IncidentServiceImpl} when omitted. */
    @ValidEnum(enumClass = IncidentPriority.class, caseSensitive = false, message = "Invalid priority")
    private String priority;

    /** Ids/names referencing assets in the Asset module - not validated for existence here. */
    private List<String> affectedAssets;

    private List<String> affectedSystems;

    private List<String> tags;

    private Instant dueDate;

    private List<String> iocIndicators;

    private List<String> mitreTechniques;
}
