package com.sentinelai.backend.notification.dto.response;

import com.sentinelai.backend.notification.model.NotificationType;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

@Data
public class NotificationResponse {
    private String id;
    private String recipientUserId;
    private NotificationType type;
    private String title;
    private String message;
    private String incidentId;
    private boolean read;
    private Map<String, String> metadata;
    private Instant createdAt;
}
