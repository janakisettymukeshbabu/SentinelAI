package com.sentinelai.backend.soc.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.soc.model.ThreatStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Body for {@code PATCH /{id}/status}. Transitioning into a terminal state
 * ({@code blocked}/{@code resolved}/{@code false_positive}) automatically
 * sets {@code resolvedAt} (see {@code SecurityEventServiceImpl}).
 */
@Getter
@Setter
@Schema(name = "UpdateSecurityEventStatusRequest")
public class UpdateSecurityEventStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = ThreatStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;
}
