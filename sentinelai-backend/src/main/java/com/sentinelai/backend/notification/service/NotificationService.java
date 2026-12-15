package com.sentinelai.backend.notification.service;

import com.sentinelai.backend.notification.dto.request.RegisterDeviceTokenRequest;
import com.sentinelai.backend.notification.dto.response.NotificationResponse;
import com.sentinelai.backend.notification.model.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface NotificationService {

    Page<NotificationResponse> getUserNotifications(String userId, boolean unreadOnly, Pageable pageable);

    long getUnreadCount(String userId);

    void markAsRead(String id, String userId);

    void markAllAsRead(String userId);

    void registerDeviceToken(String userId, RegisterDeviceTokenRequest request);

    void createNotification(String recipientUserId, NotificationType type, String title, String message, String incidentId, Map<String, String> data);
}
