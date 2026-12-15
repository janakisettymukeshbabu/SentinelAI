package com.sentinelai.backend.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code PasswordResetRequest} (see {@code src/types/auth.types.ts}).
 */
@Getter
@Setter
@Schema(name = "ForgotPasswordRequest")
public class ForgotPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
}
