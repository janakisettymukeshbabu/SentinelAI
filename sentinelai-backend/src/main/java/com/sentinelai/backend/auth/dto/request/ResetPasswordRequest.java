package com.sentinelai.backend.auth.dto.request;

import com.sentinelai.backend.common.annotation.FieldsMatch;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code PasswordReset} (see {@code src/types/auth.types.ts}).
 */
@Getter
@Setter
@FieldsMatch(first = "password", second = "confirmPassword", message = "Passwords do not match")
@Schema(name = "ResetPasswordRequest")
public class ResetPasswordRequest {

    @NotBlank(message = "Token is required")
    private String token;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @NotBlank(message = "Confirm password is required")
    private String confirmPassword;
}
