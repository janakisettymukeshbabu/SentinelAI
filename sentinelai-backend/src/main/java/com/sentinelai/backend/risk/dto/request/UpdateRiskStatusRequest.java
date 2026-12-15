package com.sentinelai.backend.risk.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.risk.model.RiskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "UpdateRiskStatusRequest")
public class UpdateRiskStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = RiskStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;
}
