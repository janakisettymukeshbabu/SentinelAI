package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.model.GapSeverity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "EvaluateControlRequest")
public class EvaluateControlRequest {

    @NotBlank(message = "Control status is required (IMPLEMENTED, NOT_IMPLEMENTED, PARTIAL, NOT_APPLICABLE)")
    @ValidEnum(enumClass = ControlStatus.class, caseSensitive = false, message = "Invalid control status")
    private String status;

    private String assessmentId;

    private String notes;

    private String remediationPlan;

    private String gapTitle;

    private String gapDescription;

    @ValidEnum(enumClass = GapSeverity.class, caseSensitive = false, message = "Invalid gap severity")
    private String gapSeverity;

    private Instant dueDate;

    private String owner;
}
