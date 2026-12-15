package com.sentinelai.backend.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service for sending mobile push notifications through the Expo Push Notification Gateway.
 * Configured with 3-second connect and 5-second read timeouts, support for optional
 * EXPO_ACCESS_TOKEN, push ticket inspection, and automated deactivation of unregistered tokens.
 */
@Service
@Slf4j
public class ExpoPushNotificationService {

    private static final String EXPO_PUSH_API_URL = "https://exp.host/--/api/v2/push/send";

    private final RestTemplate restTemplate;
    private final UserService userService;
    private final ObjectMapper objectMapper;
    private final String expoAccessToken;

    @org.springframework.beans.factory.annotation.Autowired
    public ExpoPushNotificationService(
            UserService userService,
            ObjectMapper objectMapper,
            @Value("${app.notifications.expo.access-token:${EXPO_ACCESS_TOKEN:}}") String expoAccessToken
    ) {
        this.userService = userService;
        this.objectMapper = objectMapper;
        this.expoAccessToken = (expoAccessToken != null && !expoAccessToken.isBlank()) ? expoAccessToken.trim() : null;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restTemplate = new RestTemplate(factory);
    }

    public ExpoPushNotificationService(RestTemplate restTemplate, UserService userService, ObjectMapper objectMapper, String expoAccessToken) {
        this.restTemplate = restTemplate;
        this.userService = userService;
        this.objectMapper = objectMapper;
        this.expoAccessToken = (expoAccessToken != null && !expoAccessToken.isBlank()) ? expoAccessToken.trim() : null;
    }

    public void sendPushNotification(Set<String> deviceTokens, String title, String body, Map<String, String> data) {
        sendPushNotification(null, deviceTokens, title, body, data);
    }

    public void sendPushNotification(String recipientUserId, Set<String> deviceTokens, String title, String body, Map<String, String> data) {
        if (deviceTokens == null || deviceTokens.isEmpty()) {
            return;
        }

        List<String> targetTokens = new ArrayList<>();
        List<Map<String, Object>> messages = new ArrayList<>();

        for (String token : deviceTokens) {
            if (token != null && (token.startsWith("ExpoPushToken") || token.startsWith("ExponentPushToken"))) {
                targetTokens.add(token);
                Map<String, Object> message = new HashMap<>();
                message.put("to", token);
                message.put("title", title);
                message.put("body", body);

                if (data != null && !data.isEmpty()) {
                    message.put("data", data);
                }

                messages.add(message);
            } else {
                log.warn("Skipping non-Expo push token: {}", token);
            }
        }

        if (messages.isEmpty()) {
            return;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Accept", "application/json");

            if (expoAccessToken != null && !expoAccessToken.isBlank()) {
                headers.setBearerAuth(expoAccessToken);
            }

            HttpEntity<List<Map<String, Object>>> request = new HttpEntity<>(messages, headers);

            String response = restTemplate.postForObject(EXPO_PUSH_API_URL, request, String.class);
            log.debug("Successfully sent Expo push message(s): {}", response);

            processPushTickets(recipientUserId, targetTokens, response);

        } catch (Exception e) {
            log.error("Failed to send Expo push message(s): {}", e.getMessage());
        }
    }

    private void processPushTickets(String recipientUserId, List<String> targetTokens, String responseBody) {
        if (responseBody == null || responseBody.isBlank() || recipientUserId == null) {
            return;
        }

        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode dataNode = rootNode.path("data");

            if (dataNode.isArray()) {
                for (int i = 0; i < dataNode.size(); i++) {
                    JsonNode ticket = dataNode.get(i);
                    String status = ticket.path("status").asText();

                    if ("error".equalsIgnoreCase(status)) {
                        String error = ticket.path("details").path("error").asText();
                        String message = ticket.path("message").asText();

                        if ("DeviceNotRegistered".equalsIgnoreCase(error) && i < targetTokens.size()) {
                            String invalidToken = targetTokens.get(i);
                            log.warn("Expo reported DeviceNotRegistered for token {}. Deactivating token for user {}", invalidToken, recipientUserId);
                            deactivateToken(recipientUserId, invalidToken);
                        } else {
                            log.warn("Expo push ticket error: {} - {}", error, message);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Could not parse Expo push ticket response: {}", e.getMessage());
        }
    }

    private void deactivateToken(String userId, String invalidToken) {
        try {
            User user = userService.findById(userId);
            if (user != null && user.getFcmTokens() != null) {
                boolean removed = user.getFcmTokens().remove(invalidToken);
                if (removed) {
                    userService.save(user);
                    log.info("Removed invalid device token {} for user {}", invalidToken, userId);
                }
            }
        } catch (Exception e) {
            log.error("Failed to remove invalid token {} for user {}: {}", invalidToken, userId, e.getMessage());
        }
    }
}
