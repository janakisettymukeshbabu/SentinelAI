package com.sentinelai.backend.soc.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Every field is optional - {@code null} means "leave unchanged". Status is
 * excluded here; use {@code PATCH /{id}/status}, which also sets
 * {@code resolvedAt} and recomputes MTTR bookkeeping - same
 * separation-of-concerns convention as every other module in this project.
 */
@Getter
@Setter
@Schema(name = "UpdateSecurityEventRequest")
public class UpdateSecurityEventRequest {

    private String sourceIp;

    @ValidEnum(enumClass = ThreatType.class, caseSensitive = false, message = "Invalid threat type")
    private String threatType;

    private String target;

    @ValidEnum(enumClass = ThreatSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    private String description;

    private String relatedIncidentId;

    private String assignedTo;

    private List<String> tags;

    private String rawData;
}
