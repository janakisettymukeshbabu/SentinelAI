package com.sentinelai.backend.governance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.governance.model.PolicyStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "UpdatePolicyStatusRequest")
public class UpdatePolicyStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = PolicyStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;
}
