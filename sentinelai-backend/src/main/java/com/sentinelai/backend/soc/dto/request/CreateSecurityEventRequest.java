package com.sentinelai.backend.soc.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Note: {@code status} is not settable here - every new event starts as
 * {@code NEW}, matching a real detection lifecycle (nothing is auto-blocked
 * or pre-triaged on ingestion).
 */
@Getter
@Setter
@Schema(name = "CreateSecurityEventRequest")
public class CreateSecurityEventRequest {

    @NotBlank(message = "Source is required (an IP address, or \"internal\")")
    private String sourceIp;

    @NotBlank(message = "Threat type is required")
    @ValidEnum(enumClass = ThreatType.class, caseSensitive = false, message = "Invalid threat type")
    private String threatType;

    @NotBlank(message = "Target is required")
    private String target;

    @NotBlank(message = "Severity is required")
    @ValidEnum(enumClass = ThreatSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    private String description;

    /** References an Incident by id - not validated for existence here. */
    private String relatedIncidentId;

    private String assignedTo;

    private List<String> tags;

    private String rawData;
}
