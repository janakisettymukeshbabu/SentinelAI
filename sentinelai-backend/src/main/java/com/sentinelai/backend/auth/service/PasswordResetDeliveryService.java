package com.sentinelai.backend.auth.service;

/**
 * Abstraction for out-of-band delivery of password-reset instructions
 * (e.g., transactional email). Implementations must NEVER log raw tokens,
 * URLs containing tokens, or user credentials.
 */
public interface PasswordResetDeliveryService {

    void sendPasswordReset(String recipientEmail, String userId, String rawToken);
}
