package com.sentinelai.backend.notification.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

/**
 * @deprecated Renamed to {@link ExpoPushNotificationService} to reflect actual Expo push gateway integration.
 * Kept for backward compatibility.
 */
@Deprecated
@Service
public class FcmService {

    private final ExpoPushNotificationService delegate;

    public FcmService(ExpoPushNotificationService delegate) {
        this.delegate = delegate;
    }

    public void sendPushNotification(Set<String> deviceTokens, String title, String body, Map<String, String> data) {
        delegate.sendPushNotification(deviceTokens, title, body, data);
    }
}
