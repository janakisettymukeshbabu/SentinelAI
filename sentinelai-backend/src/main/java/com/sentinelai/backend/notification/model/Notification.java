package com.sentinelai.backend.notification.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Document(collection = "notifications")
@Getter
@Setter
@Builder
public class Notification extends BaseEntity {

    @Indexed
    private String recipientUserId;

    private NotificationType type;
    private String title;
    private String message;
    private String incidentId;
    
    @Builder.Default
    private boolean read = false;

    private Map<String, String> metadata;
}
