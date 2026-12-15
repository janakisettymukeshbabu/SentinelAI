package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.GapStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "UpdateGapStatusRequest")
public class UpdateGapStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = GapStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;
}
