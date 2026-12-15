package com.sentinelai.backend.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code authService.refreshToken()} return type
 * exactly (see {@code src/services/auth.service.ts}):
 * {@code Promise<{ accessToken: string; expiresAt: string }>}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RefreshTokenResponse")
public class RefreshTokenResponseDto {

    private String accessToken;
    private String expiresAt;
}
