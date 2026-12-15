package com.sentinelai.backend.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Default safe delivery implementation used when no external transactional
 * email provider is configured. Deliberately never logs raw reset tokens.
 */
@Service
public class SafeNoOpPasswordResetDeliveryService implements PasswordResetDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(SafeNoOpPasswordResetDeliveryService.class);

    @Override
    public void sendPasswordReset(String recipientEmail, String userId, String rawToken) {
        log.info("Password reset token generated for user {} (email transport not configured; token omitted from logs)", userId);
    }
}
