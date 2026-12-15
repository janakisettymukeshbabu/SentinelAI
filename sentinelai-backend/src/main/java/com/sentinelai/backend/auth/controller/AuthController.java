package com.sentinelai.backend.auth.controller;

import com.sentinelai.backend.auth.dto.request.FirebaseLoginRequest;
import com.sentinelai.backend.auth.dto.request.ForgotPasswordRequest;
import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.dto.request.RefreshTokenRequest;
import com.sentinelai.backend.auth.dto.request.ResetPasswordRequest;
import com.sentinelai.backend.auth.dto.request.UpdateProfileRequest;
import com.sentinelai.backend.auth.dto.response.AuthResponseDto;
import com.sentinelai.backend.auth.dto.response.AuthUserDto;
import com.sentinelai.backend.auth.dto.response.MessageResponseDto;
import com.sentinelai.backend.auth.dto.response.RefreshTokenResponseDto;
import com.sentinelai.backend.auth.mapper.AuthUserMapper;
import com.sentinelai.backend.auth.service.AuthService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication endpoints. All routes are under {@code /api/v1/auth/**},
 * which {@code SecurityConfig} keeps public - except {@code GET /me}, which
 * still requires a valid access token since it identifies the caller from
 * the token's own subject claim rather than a request parameter.
 *
 * <p>Every response uses the standard {@code ApiResponse<T>} envelope
 * (see {@code common.response}), matching the frontend's {@code ApiResponse<T>}
 * exactly - no frontend changes are needed to point {@code authService} at
 * these endpoints instead of its mock implementation.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, MFA, token refresh, logout, and password reset")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final AuthUserMapper authUserMapper;

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password",
            description = "Returns access/refresh tokens directly, or requiresMfa=true with a short-lived mfaToken if the account has MFA enabled.")
    public ResponseEntity<ApiResponse<AuthResponseDto>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponseDto response = authService.login(request);
        String message = Boolean.TRUE.equals(response.getRequiresMfa()) ? "MFA verification required" : "Login successful";
        return ApiResponseFactory.ok(response, message);
    }

    @PostMapping("/employee/login")
    @Operation(summary = "Authenticate an Employee with email and password",
            description = "Strictly enforces EMPLOYEE role on the backend; rejects Issue Solvers and other roles.")
    public ResponseEntity<ApiResponse<AuthResponseDto>> loginEmployee(@Valid @RequestBody LoginRequest request) {
        AuthResponseDto response = authService.loginEmployee(request);
        String message = Boolean.TRUE.equals(response.getRequiresMfa()) ? "MFA verification required" : "Login successful";
        return ApiResponseFactory.ok(response, message);
    }

    @PostMapping("/solver/login")
    @Operation(summary = "Authenticate an Issue Solver with email and password",
            description = "Strictly enforces ISSUE_SOLVER role on the backend; rejects Employees and other roles.")
    public ResponseEntity<ApiResponse<AuthResponseDto>> loginSolver(@Valid @RequestBody LoginRequest request) {
        AuthResponseDto response = authService.loginSolver(request);
        String message = Boolean.TRUE.equals(response.getRequiresMfa()) ? "MFA verification required" : "Login successful";
        return ApiResponseFactory.ok(response, message);
    }

    @PostMapping("/firebase")
    @Operation(summary = "Authenticate with Firebase ID Token",
            description = "Verifies a Firebase ID token and returns standard access/refresh tokens.")
    public ResponseEntity<ApiResponse<AuthResponseDto>> loginWithFirebase(@Valid @RequestBody FirebaseLoginRequest request) {
        AuthResponseDto response = authService.loginWithFirebase(request);
        String message = Boolean.TRUE.equals(response.getRequiresMfa()) ? "MFA verification required" : "Login successful";
        return ApiResponseFactory.ok(response, message);
    }


    @PostMapping("/refresh-token")
    @Operation(summary = "Exchange a refresh token for a new access token")
    public ResponseEntity<ApiResponse<RefreshTokenResponseDto>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        RefreshTokenResponseDto response = authService.refreshAccessToken(request.getRefreshToken());
        return ApiResponseFactory.ok(response, "Token refreshed");
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke a refresh token, ending that session")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.getRefreshToken());
        return ApiResponseFactory.noContent("Logged out successfully");
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset link",
            description = "Always returns a generic success message, whether or not the email is registered, to avoid leaking account existence.")
    public ResponseEntity<ApiResponse<MessageResponseDto>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());
        return ApiResponseFactory.ok(
                new MessageResponseDto("If an account exists for that email, a password reset link has been sent."),
                "Request processed");
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using a token from the forgot-password email")
    public ResponseEntity<ApiResponse<MessageResponseDto>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponseFactory.ok(
                new MessageResponseDto("Password has been reset successfully"),
                "Password reset successful");
    }

    @GetMapping("/me")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get the currently authenticated user")
    public ResponseEntity<ApiResponse<AuthUserDto>> getCurrentUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new com.sentinelai.backend.common.exception.UnauthorizedException("Full authentication is required to access this resource");
        }
        User user = userService.findById(authentication.getName());
        return ApiResponseFactory.ok(authUserMapper.toAuthUserDto(user));
    }

    @PutMapping("/me")
    @org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update the currently authenticated user's profile")
    public ResponseEntity<ApiResponse<AuthUserDto>> updateCurrentUser(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        if (authentication == null || authentication.getName() == null) {
            throw new com.sentinelai.backend.common.exception.UnauthorizedException("Full authentication is required to access this resource");
        }
        User user = authService.updateProfile(authentication.getName(), request);
        return ApiResponseFactory.ok(authUserMapper.toAuthUserDto(user), "Profile updated successfully");
    }
}
