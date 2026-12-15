package com.sentinelai.backend.ai.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaChatRequest;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaChatResponse;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaMessage;
import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.model.MessageRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.lang.reflect.Field;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@ConditionalOnProperty(name = "app.ai.nvidia.enabled", havingValue = "true")
public class NvidiaAIService implements AIService {

    private static final Logger log = LoggerFactory.getLogger(NvidiaAIService.class);

    private final NvidiaAiProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Autowired
    public NvidiaAIService(NvidiaAiProperties properties, RestClient.Builder restClientBuilder, @org.springframework.lang.Nullable ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
        configureRequestFactory(restClientBuilder, properties);
        this.restClient = restClientBuilder.build();
    }

    public NvidiaAIService(NvidiaAiProperties properties, RestClient.Builder restClientBuilder) {
        this(properties, restClientBuilder, new ObjectMapper());
    }

    private static void configureRequestFactory(RestClient.Builder restClientBuilder, NvidiaAiProperties properties) {
        try {
            Field rfField = restClientBuilder.getClass().getDeclaredField("requestFactory");
            rfField.setAccessible(true);
            Object existingFactory = rfField.get(restClientBuilder);
            if (existingFactory != null && existingFactory.getClass().getName().contains("Mock")) {
                return;
            }
        } catch (Exception ignored) {
            // Fall through to configure default timeouts
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.getReadTimeoutMs()));
        restClientBuilder.requestFactory(factory);
    }

    @Override
    public String generateResponse(AIPromptContext context) {
        if (!isAvailable()) {
            return "NVIDIA AI integration is enabled, but the API key is missing. Please configure NVIDIA_API_KEY.";
        }

        int attempts = 0;
        int maxAttempts = Math.max(1, properties.getMaxRetries() + 1);
        long backoffMs = properties.getRetryBackoffMs();

        while (attempts < maxAttempts) {
            attempts++;
            try {
                NvidiaChatRequest request = buildRequest(context);
                NvidiaChatResponse response = sendChatRequest(request);

                if (response != null && response.choices() != null && !response.choices().isEmpty()) {
                    NvidiaMessage message = response.choices().get(0).message();
                    String content = message != null ? message.getDisplayContent() : null;
                    if (content != null && !content.isBlank()) {
                        return content;
                    }
                }

                return "The AI provider returned an empty or malformed response.";

            } catch (HttpClientErrorException.BadRequest e) {
                log.error("NVIDIA API bad request (HTTP 400): {}", e.getMessage());
                return "The AI request was rejected as invalid by the provider (HTTP 400: " + extractErrorMessage(e.getResponseBodyAsString()) + ").";
            } catch (HttpClientErrorException.Unauthorized e) {
                log.error("NVIDIA API authentication failed. Check API key.");
                return "Authentication failed with the AI provider. Please verify the API key configuration.";
            } catch (HttpClientErrorException.Forbidden e) {
                log.error("NVIDIA API access forbidden. Check API key permissions.");
                return "Access forbidden by the AI provider. Please verify your API key permissions.";
            } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Gone e) {
                log.error("NVIDIA API model not found or decommissioned: {}", properties.getModel());
                return "The configured AI model ('" + properties.getModel() + "') is unavailable or decommissioned (HTTP " + e.getStatusCode().value() + "). Please configure an active model such as " + properties.getModel() + ".";
            } catch (HttpClientErrorException.UnprocessableEntity e) {
                String responseBody = e.getResponseBodyAsString();
                boolean isSafetyScreening = responseBody != null &&
                        (responseBody.toLowerCase().contains("content safety")
                                || responseBody.toLowerCase().contains("safety screening")
                                || responseBody.toLowerCase().contains("safety filter"));

                if (isSafetyScreening) {
                    log.warn("NVIDIA API content safety screening triggered: {}", e.getMessage());
                    if (context.history() != null && !context.history().isEmpty()) {
                        try {
                            log.info("Retrying query with clean history following content safety screening");
                            NvidiaChatRequest cleanReq = NvidiaChatRequest.builder()
                                    .model(properties.getModel())
                                    .messages(buildCleanMessages(context, false))
                                    .temperature(0.7)
                                    .topP(0.95)
                                    .maxTokens(4096)
                                    .stream(false)
                                    .build();
                            NvidiaChatResponse retryResp = sendChatRequest(cleanReq);
                            if (retryResp != null && retryResp.choices() != null && !retryResp.choices().isEmpty()) {
                                NvidiaMessage message = retryResp.choices().get(0).message();
                                String content = message != null ? message.getDisplayContent() : null;
                                if (content != null && !content.isBlank()) {
                                    return content;
                                }
                            }
                        } catch (Exception retryEx) {
                            log.warn("Retry without history also failed: {}", retryEx.getMessage());
                        }
                    }
                    if (context.securityContextSummary() != null && !context.securityContextSummary().isBlank()) {
                        return "[SentinelAI Platform Fallback] The external AI provider flagged the prompt via automated safety screening. Current platform posture from live database:\n• "
                                + context.securityContextSummary().replace(". ", "\n• ")
                                + "\n\nPlease specify an exact incident or asset ID, or rephrase your inquiry.";
                    }
                    return "The request was flagged by the provider's automated safety filter. Please rephrase your security query with more neutral terminology.";
                } else {
                    log.warn("NVIDIA API request validation error (HTTP 422): {}", e.getMessage());
                    return "The AI provider rejected the request format or parameters (HTTP 422: " + extractErrorMessage(responseBody) + ").";
                }
            } catch (HttpClientErrorException.TooManyRequests e) {
                log.warn("NVIDIA API rate limit exceeded (attempt {}/{}).", attempts, maxAttempts);
                if (attempts < maxAttempts) {
                    try {
                        Thread.sleep(backoffMs * attempts);
                        continue;
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return "The AI provider is currently rate-limited (HTTP 429). Please try again later.";
                    }
                }
                return "The AI provider is currently rate-limited (HTTP 429). Please try again later.";
            } catch (HttpServerErrorException e) {
                log.error("NVIDIA API server error (HTTP {}): attempt {}/{}", e.getStatusCode().value(), attempts, maxAttempts);
                if (attempts < maxAttempts) {
                    try {
                        Thread.sleep(backoffMs * attempts);
                        continue;
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return "The AI provider encountered a server error (HTTP " + e.getStatusCode().value() + "). Please try again later.";
                    }
                }
                return "The AI provider encountered a server error (HTTP " + e.getStatusCode().value() + "). Please try again later.";
            } catch (ResourceAccessException e) {
                log.error("NVIDIA API connection error or timeout (attempt {}/{}): {}", attempts, maxAttempts, e.getMessage());
                if (attempts < maxAttempts) {
                    try {
                        Thread.sleep(backoffMs * attempts);
                        continue;
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return resolveTimeoutMessage(e);
                    }
                }
                return resolveTimeoutMessage(e);
            } catch (NvidiaAiException e) {
                log.warn("NVIDIA API response validation failed: {}", e.getMessage());
                return e.getMessage();
            } catch (RestClientException e) {
                if (isTimeoutOrConnectionException(e)) {
                    log.error("NVIDIA API timeout/connection error (attempt {}/{}): {}", attempts, maxAttempts, e.getMessage());
                    if (attempts < maxAttempts) {
                        try {
                            Thread.sleep(backoffMs * attempts);
                            continue;
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return resolveTimeoutMessage(e);
                        }
                    }
                    return resolveTimeoutMessage(e);
                }
                log.error("Unexpected error calling NVIDIA API.", e);
                return "An unexpected error occurred while communicating with the AI provider.";
            }
        }

        return "Connection to the AI provider timed out or failed.";
    }

    private NvidiaChatResponse sendChatRequest(NvidiaChatRequest request) {
        String endpoint = properties.getBaseUrl() + "/chat/completions";
        log.debug("Sending chat completion request to NVIDIA NIM: endpoint={}, model={}", endpoint, request.model());

        ResponseEntity<byte[]> responseEntity = restClient.post()
                .uri(endpoint)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toEntity(byte[].class);

        return parseAndValidateResponse(responseEntity);
    }

    private NvidiaChatResponse parseAndValidateResponse(ResponseEntity<byte[]> responseEntity) {
        if (responseEntity == null) {
            log.warn("NVIDIA API response entity is null");
            throw new NvidiaAiException("The AI provider returned an empty response.");
        }

        MediaType contentType = responseEntity.getHeaders().getContentType();
        long contentLength = responseEntity.getHeaders().getContentLength();
        byte[] bodyBytes = responseEntity.getBody();

        log.debug("NVIDIA API response metadata - Status: {}, Content-Type: {}, Content-Length: {}, Body byte length: {}",
                responseEntity.getStatusCode(), contentType, contentLength, bodyBytes != null ? bodyBytes.length : 0);

        if (bodyBytes == null || bodyBytes.length == 0) {
            log.warn("NVIDIA API returned empty response body (Content-Type: {})", contentType);
            throw new NvidiaAiException("The AI provider returned an empty response body.");
        }

        String bodyString = new String(bodyBytes, StandardCharsets.UTF_8).trim();
        if (bodyString.isEmpty()) {
            log.warn("NVIDIA API returned blank response body (Content-Type: {})", contentType);
            throw new NvidiaAiException("The AI provider returned an empty response body.");
        }

        // Validate that body is JSON before attempting deserialization
        if (!isJsonContent(bodyString)) {
            if (bodyString.startsWith("<") || (contentType != null && contentType.includes(MediaType.TEXT_HTML))) {
                log.error("NVIDIA API returned HTML gateway response instead of JSON. Preview: {}", safePreview(bodyString));
                throw new NvidiaAiException("The AI provider gateway returned an HTML error response instead of JSON.");
            }
            log.error("NVIDIA API returned non-JSON content. Content-Type: {}, Preview: {}", contentType, safePreview(bodyString));
            throw new NvidiaAiException("The AI provider returned an invalid non-JSON response (" + (contentType != null ? contentType : "unknown") + ").");
        }

        try {
            NvidiaChatResponse chatResponse = objectMapper.readValue(bodyString, NvidiaChatResponse.class);
            if (chatResponse == null || chatResponse.choices() == null || chatResponse.choices().isEmpty()) {
                log.warn("NVIDIA API JSON response contained no choices: {}", safePreview(bodyString));
                throw new NvidiaAiException("The AI provider returned a response with no choices.");
            }
            return chatResponse;
        } catch (JsonProcessingException e) {
            log.error("Failed to parse NVIDIA API response JSON: {}", e.getMessage());
            throw new NvidiaAiException("The AI provider returned an invalid JSON response structure.");
        }
    }

    private boolean isJsonContent(String s) {
        if (s == null || s.isBlank()) {
            return false;
        }
        String trimmed = s.trim();
        if ((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            try {
                objectMapper.readTree(trimmed);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    private String safePreview(String s) {
        if (s == null) {
            return "null";
        }
        String sanitized = s.replaceAll("(?i)bearer\\s+[a-zA-Z0-9_\\-\\.]+", "Bearer [REDACTED]");
        if (sanitized.length() > 200) {
            return sanitized.substring(0, 200) + "... [truncated]";
        }
        return sanitized;
    }

    private boolean isTimeoutOrConnectionException(Throwable t) {
        Throwable curr = t;
        while (curr != null) {
            if (curr instanceof SocketTimeoutException || curr instanceof ConnectException) {
                return true;
            }
            String msg = curr.getMessage() != null ? curr.getMessage().toLowerCase() : "";
            if (msg.contains("timed out") || msg.contains("connection refused") || msg.contains("connect timed out")) {
                return true;
            }
            if (curr.getCause() == curr) break;
            curr = curr.getCause();
        }
        return false;
    }

    private String resolveTimeoutMessage(Throwable t) {
        Throwable curr = t;
        while (curr != null) {
            if (curr instanceof SocketTimeoutException) {
                String msg = curr.getMessage() != null ? curr.getMessage().toLowerCase() : "";
                if (msg.contains("connect")) {
                    return "Connection to the AI provider timed out.";
                }
                return "Request to the AI provider timed out during processing. Please try again.";
            }
            if (curr instanceof ConnectException) {
                return "Connection to the AI provider could not be established.";
            }
            String msg = curr.getMessage() != null ? curr.getMessage().toLowerCase() : "";
            if (msg.contains("read timed out") || msg.contains("timed out during")) {
                return "Request to the AI provider timed out during processing. Please try again.";
            }
            if (msg.contains("connect timed out") || msg.contains("connection timed out")) {
                return "Connection to the AI provider timed out.";
            }
            if (curr.getCause() == curr) break;
            curr = curr.getCause();
        }
        return "Connection to the AI provider timed out or failed.";
    }

    private NvidiaChatRequest buildRequest(AIPromptContext context) {
        return NvidiaChatRequest.builder()
                .model(properties.getModel())
                .messages(buildCleanMessages(context, true))
                .temperature(0.7)
                .topP(0.95)
                .maxTokens(4096)
                .stream(false)
                .build();
    }

    private List<NvidiaMessage> buildCleanMessages(AIPromptContext context, boolean includeHistory) {
        List<NvidiaMessage> messages = new ArrayList<>();

        String systemPrompt = "You are SentinelAI, an enterprise cybersecurity intelligence assistant. "
                + "You assist security analysts and administrators by analyzing security incidents, assessing vulnerability severities, "
                + "explaining cybersecurity risks, evaluating compliance frameworks, and providing remediation guidance. "
                + "You provide read-only advisory analysis.";
        if (context.securityContextSummary() != null && !context.securityContextSummary().isBlank()) {
            systemPrompt += "\n\nCurrent platform posture: " + context.securityContextSummary();
        }
        messages.add(new NvidiaMessage("system", systemPrompt));

        if (includeHistory && context.history() != null && !context.history().isEmpty()) {
            List<ChatMessageEntry> rawHistory = context.history();
            Set<Integer> skipIndices = new HashSet<>();
            for (int i = 0; i < rawHistory.size(); i++) {
                ChatMessageEntry entry = rawHistory.get(i);
                if (entry.getContent() == null || entry.getContent().isBlank()) {
                    skipIndices.add(i);
                    continue;
                }
                String c = entry.getContent().toLowerCase();
                if (c.contains("safety filter")
                        || c.contains("content safety screening")
                        || c.contains("unprocessable entity")
                        || c.contains("unexpected error occurred")
                        || c.contains("timed out")
                        || c.contains("rate-limited")
                        || c.contains("server error")
                        || c.contains("platform fallback")) {
                    skipIndices.add(i);
                    // Also prune the user message that caused this flagged/error turn
                    if (i > 0 && rawHistory.get(i - 1).getRole() == MessageRole.USER) {
                        skipIndices.add(i - 1);
                    }
                }
            }

            List<NvidiaMessage> filteredHistory = new ArrayList<>();
            for (int i = 0; i < rawHistory.size(); i++) {
                if (!skipIndices.contains(i)) {
                    ChatMessageEntry entry = rawHistory.get(i);
                    String role = entry.getRole().name().toLowerCase();
                    filteredHistory.add(new NvidiaMessage(role, entry.getContent()));
                }
            }

            // Ensure alternating user/assistant message roles
            for (NvidiaMessage curr : filteredHistory) {
                if (messages.size() > 1) { // after system prompt
                    String lastRole = messages.get(messages.size() - 1).role();
                    if (lastRole.equals(curr.role())) {
                        continue;
                    }
                }
                messages.add(curr);
            }

            // If the trailing history message is a user role, prune it so adding current userMessage does not create double user turns
            if (messages.size() > 1 && "user".equals(messages.get(messages.size() - 1).role())) {
                messages.remove(messages.size() - 1);
            }
        }

        messages.add(new NvidiaMessage("user", context.userMessage()));
        return messages;
    }

    private String extractErrorMessage(String body) {
        if (body == null || body.isBlank()) {
            return "Request validation failed";
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            if (root.has("error") && root.get("error").has("message")) {
                return root.get("error").get("message").asText();
            }
            if (root.has("message")) {
                return root.get("message").asText();
            }
            if (root.has("detail")) {
                return root.get("detail").asText();
            }
        } catch (Exception ignored) {
        }
        return "Validation failed";
    }

    @Override
    public boolean isAvailable() {
        return properties.getApiKey() != null 
                && !properties.getApiKey().isBlank()
                && !"change-me".equalsIgnoreCase(properties.getApiKey().trim());
    }

    @Override
    public String providerName() {
        return "nvidia";
    }

    public static class NvidiaAiException extends RuntimeException {
        public NvidiaAiException(String message) {
            super(message);
        }
    }
}
