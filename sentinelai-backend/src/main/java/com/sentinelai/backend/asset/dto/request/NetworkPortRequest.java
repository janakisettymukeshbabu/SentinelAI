package com.sentinelai.backend.asset.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.asset.model.NetworkProtocol;
import com.sentinelai.backend.asset.model.PortState;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "NetworkPortRequest")
public class NetworkPortRequest {

    @Min(value = 0, message = "Port must be between 0 and 65535")
    @Max(value = 65535, message = "Port must be between 0 and 65535")
    private int port;

    @NotBlank(message = "Protocol is required")
    @ValidEnum(enumClass = NetworkProtocol.class, message = "Protocol must be TCP or UDP")
    private String protocol;

    private String service;

    @NotBlank(message = "State is required")
    @ValidEnum(enumClass = PortState.class, caseSensitive = false, message = "State must be one of: open, closed, filtered")
    private String state;
}
