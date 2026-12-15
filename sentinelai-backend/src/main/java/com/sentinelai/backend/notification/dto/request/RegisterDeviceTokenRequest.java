package com.sentinelai.backend.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterDeviceTokenRequest {
    @NotBlank(message = "Token is required")
    private String token;
    
    private String platform;
}
