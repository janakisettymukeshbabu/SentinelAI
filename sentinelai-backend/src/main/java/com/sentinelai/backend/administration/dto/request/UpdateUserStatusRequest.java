package com.sentinelai.backend.administration.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.user.model.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "UpdateUserStatusRequest")
public class UpdateUserStatusRequest {

    @NotBlank(message = "Status is required")
    @ValidEnum(enumClass = UserStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;
}
