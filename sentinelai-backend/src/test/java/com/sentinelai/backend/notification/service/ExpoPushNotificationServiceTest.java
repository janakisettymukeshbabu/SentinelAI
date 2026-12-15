package com.sentinelai.backend.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.web.client.RestTemplate;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpoPushNotificationServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private UserService userService;

    private ObjectMapper objectMapper;
    private ExpoPushNotificationService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new ExpoPushNotificationService(restTemplate, userService, objectMapper, "test-expo-token-123");
    }

    @Test
    @DisplayName("Successfully sends push notification for valid Expo tokens with Bearer auth")
    void testSendPushNotificationSuccess() {
        String mockResponse = "{\"data\":[{\"status\":\"ok\",\"id\":\"ticket-uuid-001\"}]}";
        when(restTemplate.postForObject(anyString(), any(HttpEntity.class), eq(String.class))).thenReturn(mockResponse);

        Set<String> tokens = Set.of("ExpoPushToken[test-device-token-123]");
        assertDoesNotThrow(() -> service.sendPushNotification("user-1", tokens, "Incident Alert", "High severity incident", Map.of("id", "inc-1")));

        verify(restTemplate).postForObject(eq("https://exp.host/--/api/v2/push/send"), any(HttpEntity.class), eq(String.class));
    }

    @Test
    @DisplayName("Deactivates invalid token when Expo returns DeviceNotRegistered ticket")
    void testDeactivatesDeviceNotRegisteredToken() {
        String mockResponse = "{\"data\":[{\"status\":\"error\",\"message\":\"Recipient not registered\",\"details\":{\"error\":\"DeviceNotRegistered\"}}]}";
        when(restTemplate.postForObject(anyString(), any(HttpEntity.class), eq(String.class))).thenReturn(mockResponse);

        User user = new User();
        user.setId("user-1");
        Set<String> tokens = new HashSet<>();
        tokens.add("ExpoPushToken[unregistered-device-token]");
        user.setFcmTokens(tokens);

        when(userService.findById("user-1")).thenReturn(user);

        service.sendPushNotification("user-1", Set.of("ExpoPushToken[unregistered-device-token]"), "Alert", "Body", null);

        assertFalse(user.getFcmTokens().contains("ExpoPushToken[unregistered-device-token]"));
        verify(userService).save(user);
    }

    @Test
    @DisplayName("Skips non-Expo tokens and does not call remote API if no valid Expo tokens exist")
    void testSkipsNonExpoTokens() {
        Set<String> nonExpoTokens = Set.of("invalid-token", "raw-fcm-token-without-prefix");
        service.sendPushNotification("user-1", nonExpoTokens, "Alert", "Body", null);

        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }
}
