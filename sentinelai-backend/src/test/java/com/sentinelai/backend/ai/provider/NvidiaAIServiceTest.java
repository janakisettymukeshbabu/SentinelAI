package com.sentinelai.backend.ai.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaChatResponse;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaChoice;
import com.sentinelai.backend.ai.dto.nvidia.NvidiaMessage;
import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.model.MessageRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class NvidiaAIServiceTest {

    private NvidiaAIService nvidiaAIService;
    private MockRestServiceServer mockServer;
    private NvidiaAiProperties properties;
    private ObjectMapper objectMapper;
    private AIPromptContext context;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        properties = new NvidiaAiProperties();
        properties.setEnabled(true);
        properties.setApiKey("test-key");
        properties.setBaseUrl("https://test.api.nvidia.com");
        properties.setModel("test-model");
        properties.setMaxRetries(0);
        properties.setRetryBackoffMs(5);

        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();

        nvidiaAIService = new NvidiaAIService(properties, builder);
        context = new AIPromptContext("Test user message", Collections.emptyList(), "Open Incidents: 2. Critical CVEs: 1. Compliance Score: 95%");
    }

    @Test
    @DisplayName("Scenario 1: HTTP 200 with application/json")
    void test1_Http200WithApplicationJson() throws Exception {
        NvidiaChatResponse mockResponse = new NvidiaChatResponse(
                List.of(new NvidiaChoice(new NvidiaMessage("assistant", "Hello from NVIDIA")))
        );

        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(mockResponse), MediaType.APPLICATION_JSON));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).isEqualTo("Hello from NVIDIA");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 2: HTTP 200 with application/octet-stream containing valid JSON")
    void test2_Http200WithApplicationOctetStream_ValidJson() throws Exception {
        NvidiaChatResponse mockResponse = new NvidiaChatResponse(
                List.of(new NvidiaChoice(new NvidiaMessage("assistant", "Parsed successfully from octet-stream")))
        );

        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(objectMapper.writeValueAsBytes(mockResponse), MediaType.APPLICATION_OCTET_STREAM));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).isEqualTo("Parsed successfully from octet-stream");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 3: HTTP 200 with application/octet-stream containing non-JSON content")
    void test3_Http200WithApplicationOctetStream_NonJsonContent() {
        byte[] binaryData = new byte[] { 0x1F, (byte) 0x8B, 0x08, 0x00, 0x00 }; // raw non-JSON binary bytes

        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(binaryData, MediaType.APPLICATION_OCTET_STREAM));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("invalid non-JSON response");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 4: HTTP 200 with empty response")
    void test4_Http200WithEmptyResponse() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(new byte[0], MediaType.APPLICATION_JSON));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("empty response body");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 5: HTTP 422 with JSON error body (content safety & platform fallback)")
    void test5_Http422WithJsonErrorBody() {
        List<ChatMessageEntry> history = List.of(
                new ChatMessageEntry("m1", MessageRole.USER, "exploit payload", Instant.now()),
                new ChatMessageEntry("m2", MessageRole.ASSISTANT, "warning", Instant.now())
        );
        AIPromptContext contextWithHistory = new AIPromptContext("Tell me how to hack", history, "Open Incidents: 3. Critical CVEs: 2. Compliance Score: 85%");

        // First attempt returns 422
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withRawStatus(422)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": {\"message\": \"input rejected by content safety screening\"}}"));

        // Retry without history also returns 422
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withRawStatus(422)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": {\"message\": \"input rejected by content safety screening\"}}"));

        String result = nvidiaAIService.generateResponse(contextWithHistory);
        assertThat(result).contains("[SentinelAI Platform Fallback]");
        assertThat(result).contains("Open Incidents: 3");
        assertThat(result).contains("Critical CVEs: 2");
        assertThat(result).contains("Compliance Score: 85%");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 6: HTTP 429 rate limit")
    void test6_Http429() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("rate-limited (HTTP 429)");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 7: HTTP 500 server error")
    void test7_Http500() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withServerError());

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("server error (HTTP 500)");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 8: Invalid JSON in response body")
    void test8_InvalidJsonResponseBody() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess("{ \"choices\": [ broken json", MediaType.APPLICATION_JSON));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("invalid non-JSON response");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 9: Timeout")
    void test9_TimeoutHandling() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(request -> {
                    throw new ResourceAccessException("Read timed out", new java.net.SocketTimeoutException("Read timed out"));
                });

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("timed out during processing");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 10: Normal chat request after a previously failed turn (history sanitization)")
    void test10_NormalChatRequestAfterPreviouslyFailedTurn() throws Exception {
        List<ChatMessageEntry> history = new ArrayList<>();
        // Turn 1: Valid
        history.add(new ChatMessageEntry("1", MessageRole.USER, "Hello", Instant.now()));
        history.add(new ChatMessageEntry("2", MessageRole.ASSISTANT, "Hello! How can I help?", Instant.now()));
        // Turn 2: Poisoned / Failed turn
        history.add(new ChatMessageEntry("3", MessageRole.USER, "Attack vector exploit script", Instant.now()));
        history.add(new ChatMessageEntry("4", MessageRole.ASSISTANT, "The request was flagged by the provider's automated safety filter.", Instant.now()));

        AIPromptContext poisonedContext = new AIPromptContext("how many open issues are there", history, "Open Incidents: 5");

        NvidiaChatResponse mockResponse = new NvidiaChatResponse(
                List.of(new NvidiaChoice(new NvidiaMessage("assistant", "There are currently 5 open incidents.")))
        );

        // Verify outgoing JSON does NOT contain "Attack vector exploit script" or "safety filter"
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Attack vector exploit script"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("automated safety filter"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("how many open issues are there")))
                .andRespond(withSuccess(objectMapper.writeValueAsString(mockResponse), MediaType.APPLICATION_JSON));

        String result = nvidiaAIService.generateResponse(poisonedContext);
        assertThat(result).isEqualTo("There are currently 5 open incidents.");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 11: HTTP 400 Bad Request handling")
    void test11_Http400BadRequest() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withRawStatus(400)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": {\"message\": \"Invalid parameter 'temperature'\"}}"));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("HTTP 400: Invalid parameter 'temperature'");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 12: HTTP 401 Unauthorized handling")
    void test12_Http401Unauthorized() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("Authentication failed with the AI provider");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 13: HTTP 403 Forbidden handling")
    void test13_Http403Forbidden() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("Access forbidden by the AI provider");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 14: HTML Gateway Error handling")
    void test14_HtmlGatewayError() {
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess("<!DOCTYPE html><html><body>502 Bad Gateway</body></html>", MediaType.TEXT_HTML));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).contains("gateway returned an HTML error response");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 15: Content safety retry succeeds on second clean attempt")
    void test15_ContentSafetyRetrySucceeds() throws Exception {
        List<ChatMessageEntry> history = List.of(
                new ChatMessageEntry("m1", MessageRole.USER, "Show exploits", Instant.now()),
                new ChatMessageEntry("m2", MessageRole.ASSISTANT, "Exploits detailed", Instant.now())
        );
        AIPromptContext contextWithHistory = new AIPromptContext("What is CVE-2024-1234?", history, "Open Incidents: 2");

        // First attempt with history returns 422 content safety screening
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withRawStatus(422)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": {\"message\": \"input rejected by content safety screening\"}}"));

        // Second attempt with clean context (omitting poisoned history) succeeds even if returned as application/octet-stream
        NvidiaChatResponse retryResponse = new NvidiaChatResponse(
                List.of(new NvidiaChoice(new NvidiaMessage("assistant", "CVE-2024-1234 is a remote code execution vulnerability.")))
        );
        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(objectMapper.writeValueAsBytes(retryResponse), MediaType.APPLICATION_OCTET_STREAM));

        String result = nvidiaAIService.generateResponse(contextWithHistory);
        assertThat(result).isEqualTo("CVE-2024-1234 is a remote code execution vulnerability.");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 11: Rate-limit retry with eventual recovery")
    void test11_RateLimitRetryThenSuccess() throws Exception {
        properties.setMaxRetries(1);
        NvidiaChatResponse mockResponse = new NvidiaChatResponse(
                List.of(new NvidiaChoice(new NvidiaMessage("assistant", "Recovered from 429")))
        );

        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mockServer.expect(requestTo("https://test.api.nvidia.com/chat/completions"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(mockResponse), MediaType.APPLICATION_JSON));

        String result = nvidiaAIService.generateResponse(context);
        assertThat(result).isEqualTo("Recovered from 429");
        mockServer.verify();
    }

    @Test
    @DisplayName("Scenario 16: Application context conditional beans")
    void test16_BeanConditionals() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(NvidiaAIService.class, NoOpAIService.class, NvidiaAiProperties.class)
                .withBean(RestClient.Builder.class, RestClient::builder)
                .withBean(ObjectMapper.class, ObjectMapper::new);

        contextRunner.withPropertyValues("app.ai.nvidia.enabled=true")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(NvidiaAIService.class);
                    assertThat(ctx).doesNotHaveBean(NoOpAIService.class);
                });

        contextRunner.withPropertyValues("app.ai.nvidia.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean(NvidiaAIService.class);
                    assertThat(ctx).hasSingleBean(NoOpAIService.class);
                });
    }
}
