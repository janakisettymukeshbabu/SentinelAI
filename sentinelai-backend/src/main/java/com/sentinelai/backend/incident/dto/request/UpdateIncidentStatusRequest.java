package com.sentinelai.backend.incident.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.incident.model.IncidentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Body for {@code PATCH /{id}/status}. {@code note}, if provided, is recorded
 * as the description of the timeline entry {@code IncidentServiceImpl}
 * appends for this transition.
 */
@Getter
@Setter
@Schema(name = "UpdateIncidentStatusRequest")
public class UpdateIncidentStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = IncidentStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;

    private String note;
}
