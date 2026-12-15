package com.sentinelai.backend.auth.service;

import com.sentinelai.backend.auth.dto.request.FirebaseLoginRequest;
import com.sentinelai.backend.auth.dto.request.LoginRequest;
import com.sentinelai.backend.auth.dto.request.ResetPasswordRequest;
import com.sentinelai.backend.auth.dto.response.AuthResponseDto;
import com.sentinelai.backend.auth.dto.response.RefreshTokenResponseDto;

import com.sentinelai.backend.auth.dto.request.UpdateProfileRequest;
import com.sentinelai.backend.user.model.User;

public interface AuthService {

    AuthResponseDto login(LoginRequest request);

    AuthResponseDto loginEmployee(LoginRequest request);

    AuthResponseDto loginSolver(LoginRequest request);

    AuthResponseDto loginWithFirebase(FirebaseLoginRequest request);

    RefreshTokenResponseDto refreshAccessToken(String rawRefreshToken);

    void logout(String rawRefreshToken);

    /**
     * Always succeeds from the caller's perspective (no user-enumeration via
     * response timing/content) regardless of whether the email is registered.
     */
    void forgotPassword(String email);

    void resetPassword(ResetPasswordRequest request);

    User updateProfile(String userId, UpdateProfileRequest request);
}
