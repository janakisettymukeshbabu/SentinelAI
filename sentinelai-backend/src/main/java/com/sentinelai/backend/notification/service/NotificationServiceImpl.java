package com.sentinelai.backend.notification.service;

import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.notification.dto.request.RegisterDeviceTokenRequest;
import com.sentinelai.backend.notification.dto.response.NotificationResponse;
import com.sentinelai.backend.notification.model.Notification;
import com.sentinelai.backend.notification.model.NotificationType;
import com.sentinelai.backend.notification.repository.NotificationRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserService userService;
    private final ExpoPushNotificationService expoPushNotificationService;
    private java.util.concurrent.Executor pushExecutor = java.util.concurrent.ForkJoinPool.commonPool();

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserService userService,
            ExpoPushNotificationService expoPushNotificationService
    ) {
        this.notificationRepository = notificationRepository;
        this.userService = userService;
        this.expoPushNotificationService = expoPushNotificationService;
    }

    public void setPushExecutor(java.util.concurrent.Executor pushExecutor) {
        this.pushExecutor = pushExecutor;
    }

    @Override
    public Page<NotificationResponse> getUserNotifications(String userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly ?
                notificationRepository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(userId, pageable) :
                notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable);
        return page.map(this::toResponse);
    }

    @Override
    public long getUnreadCount(String userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Override
    public void markAsRead(String id, String userId) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Notification", id));
        if (!notification.getRecipientUserId().equals(userId)) {
            throw ResourceNotFoundException.of("Notification", id);
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    public void markAllAsRead(String userId) {
        List<Notification> unread = notificationRepository.findByRecipientUserIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Override
    public void registerDeviceToken(String userId, RegisterDeviceTokenRequest request) {
        User user = userService.findById(userId);
        user.getFcmTokens().add(request.getToken());
        userService.save(user);
    }

    @Override
    public void createNotification(String recipientUserId, NotificationType type, String title, String message, String incidentId, Map<String, String> data) {
        Notification notification = Notification.builder()
                .recipientUserId(recipientUserId)
                .type(type)
                .title(title)
                .message(message)
                .incidentId(incidentId)
                .metadata(data)
                .build();
        
        notificationRepository.save(notification);

        // Reliable asynchronous dispatch: do not block the incident or caller thread
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                User user = userService.findById(recipientUserId);
                if (user != null) {
                    Set<String> tokens = user.getFcmTokens();
                    if (tokens != null && !tokens.isEmpty()) {
                        Map<String, String> pushData = data != null ? new java.util.HashMap<>(data) : new java.util.HashMap<>();
                        if (incidentId != null) {
                            pushData.put("incidentId", incidentId);
                        }
                        if (type != null) {
                            pushData.put("type", type.name());
                        }
                        expoPushNotificationService.sendPushNotification(recipientUserId, tokens, title, message, pushData);
                    }
                }
            } catch (Exception e) {
                log.error("Failed to retrieve user or send push notification asynchronously: {}", e.getMessage());
            }
        }, pushExecutor);
    }
    
    private NotificationResponse toResponse(Notification notification) {
        NotificationResponse res = new NotificationResponse();
        res.setId(notification.getId());
        res.setRecipientUserId(notification.getRecipientUserId());
        res.setType(notification.getType());
        res.setTitle(notification.getTitle());
        res.setMessage(notification.getMessage());
        res.setIncidentId(notification.getIncidentId());
        res.setRead(notification.isRead());
        res.setMetadata(notification.getMetadata());
        res.setCreatedAt(notification.getCreatedAt());
        return res;
    }
}
