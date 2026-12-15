package com.sentinelai.backend.notification.service;

import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.notification.dto.request.RegisterDeviceTokenRequest;
import com.sentinelai.backend.notification.model.Notification;
import com.sentinelai.backend.notification.model.NotificationType;
import com.sentinelai.backend.notification.repository.NotificationRepository;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserService userService;

    @Mock
    private ExpoPushNotificationService expoPushNotificationService;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private User user;

    @BeforeEach
    void setUp() {
        notificationService.setPushExecutor(Runnable::run);
        user = new User();
        user.setId("user123");
        user.setFcmTokens(new HashSet<>());
    }

    @Test
    void markAsRead_success() {
        Notification n = Notification.builder().recipientUserId("user123").read(false).build();
        n.setId("notif-1");
        
        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(n));
        
        notificationService.markAsRead("notif-1", "user123");
        assertTrue(n.isRead());
        verify(notificationRepository).save(n);
    }

    @Test
    void markAsRead_unauthorizedThrowsException() {
        Notification n = Notification.builder().recipientUserId("otherUser").read(false).build();
        n.setId("notif-1");
        
        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(n));
        
        assertThrows(ResourceNotFoundException.class, () -> notificationService.markAsRead("notif-1", "user123"));
        verify(notificationRepository, never()).save(n);
    }

    @Test
    void markAllAsRead_success() {
        Notification n1 = Notification.builder().recipientUserId("user123").read(false).build();
        Notification n2 = Notification.builder().recipientUserId("user123").read(false).build();
        
        when(notificationRepository.findByRecipientUserIdAndReadFalse("user123")).thenReturn(List.of(n1, n2));
        
        notificationService.markAllAsRead("user123");
        
        assertTrue(n1.isRead());
        assertTrue(n2.isRead());
        verify(notificationRepository).saveAll(any());
    }

    @Test
    void registerDeviceToken_handlesMultipleTokens() {
        user.getFcmTokens().add("token1");
        when(userService.findById("user123")).thenReturn(user);
        
        RegisterDeviceTokenRequest req = new RegisterDeviceTokenRequest();
        req.setToken("token2");
        
        notificationService.registerDeviceToken("user123", req);
        
        assertEquals(2, user.getFcmTokens().size());
        assertTrue(user.getFcmTokens().contains("token2"));
        verify(userService).save(user);
    }

    @Test
    void createNotification_sendsPushIfTokenExists() {
        user.getFcmTokens().add("token1");
        when(userService.findById("user123")).thenReturn(user);
        when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        
        notificationService.createNotification(
                "user123", NotificationType.INCIDENT_ASSIGNED, "Title", "Body", "INC-1", Map.of("screen", "inc")
        );
        
        verify(notificationRepository).save(any(Notification.class));
        verify(expoPushNotificationService).sendPushNotification(eq("user123"), eq(user.getFcmTokens()), eq("Title"), eq("Body"), any());
    }
    
    @Test
    void createNotification_doesNotFailIfPushFails() {
        user.getFcmTokens().add("token1");
        when(userService.findById("user123")).thenReturn(user);
        when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        
        doThrow(new RuntimeException("Expo gateway down")).when(expoPushNotificationService).sendPushNotification(any(), any(), any(), any(), any());
        
        assertDoesNotThrow(() -> notificationService.createNotification(
                "user123", NotificationType.INCIDENT_ASSIGNED, "Title", "Body", "INC-1", null
        ));
        
        verify(notificationRepository).save(any(Notification.class));
    }
}
