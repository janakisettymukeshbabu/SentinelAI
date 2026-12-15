package com.sentinelai.backend.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Body shape shared by {@code POST /auth/refresh-token} and
 * {@code POST /auth/logout} - both only need the raw refresh token.
 */
@Getter
@Setter
@Schema(name = "RefreshTokenRequest")
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;
}
