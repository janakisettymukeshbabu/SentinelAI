package com.sentinelai.backend.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code AuthResponse} exactly (see {@code src/types/auth.types.ts}):
 * <pre>
 * interface AuthResponse {
 *   user: AuthUser; accessToken: string; refreshToken: string; expiresAt: string;
 *   requiresMfa?: boolean; mfaToken?: string;
 * }
 * </pre>
 * When {@code requiresMfa} is true, {@code accessToken}/{@code refreshToken}/
 * {@code expiresAt} are sent as empty strings (never real tokens) - the
 * frontend's {@code AuthContext.login} only reads {@code mfaToken} in that
 * branch, so this is safe and keeps this DTO's shape identical to the
 * frontend's non-optional field declarations.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AuthResponse")
public class AuthResponseDto {

    private AuthUserDto user;
    private String accessToken;
    private String refreshToken;
    private String expiresAt;
    private Boolean requiresMfa;
    private String mfaToken;
}
