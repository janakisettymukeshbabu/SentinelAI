package com.sentinelai.backend.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code AuthCredentials} (see {@code src/types/auth.types.ts}).
 */
@Getter
@Setter
@Schema(name = "LoginRequest")
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    private boolean rememberMe;

    /**
     * Optional portal context (e.g. "employee" or "issue_solver") used by mobile
     * clients to enforce role boundaries server-side during authentication.
     */
    private String portal;
}
