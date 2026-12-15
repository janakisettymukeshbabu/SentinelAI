package com.sentinelai.backend.ioc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinelai.backend.ioc.client.UrlscanClientImpl;
import com.sentinelai.backend.ioc.client.dto.UrlscanResultResponse;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitResponse;
import com.sentinelai.backend.ioc.config.UrlscanProperties;
import com.sentinelai.backend.ioc.service.ThreatIntelligenceResult;
import com.sentinelai.backend.ioc.service.UrlscanThreatIntelligenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UrlscanThreatIntelligenceServiceTest {

    private UrlscanProperties properties;
    private MockRestServiceServer mockServer;
    private UrlscanClientImpl client;
    private UrlscanThreatIntelligenceService service;
    private ObjectMapper objectMapper;

    private static final String TEST_API_KEY = "test-secret-key-12345";
    private static final String BASE_URL = "https://urlscan.io";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        properties = new UrlscanProperties();
        properties.setEnabled(true);
        properties.setApiKey(TEST_API_KEY);
        properties.setBaseUrl(BASE_URL);
        properties.setVisibility("private");
        properties.setInitialDelayMs(10);
        properties.setMaxDelayMs(50);
        properties.setMaxAttempts(3);
        properties.setPollTimeoutSeconds(5);

        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();

        client = new UrlscanClientImpl(properties, builder);
        service = new UrlscanThreatIntelligenceService(client);
    }

    @Test
    @DisplayName("1. Successful scan submission and result retrieval")
    void testSuccessfulScanAndResultRetrieval() throws Exception {
        String testUuid = "01a091d2-test-scan-uuid";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .url("https://suspicious-test.example.com")
                .visibility("private")
                .build();

        UrlscanResultResponse.Page page = new UrlscanResultResponse.Page();
        page.setUrl("https://suspicious-test.example.com/login");
        page.setDomain("suspicious-test.example.com");
        page.setTitle("Phishing Login Page");
        page.setStatus(200);
        page.setIp("198.51.100.22");

        UrlscanResultResponse.Task task = new UrlscanResultResponse.Task();
        task.setReportURL("https://urlscan.io/result/" + testUuid);
        task.setScreenshotURL("https://urlscan.io/screenshots/" + testUuid + ".png");

        UrlscanResultResponse.Lists lists = new UrlscanResultResponse.Lists();
        lists.setDomains(List.of("suspicious-test.example.com", "stealer-backend.xyz"));
        lists.setIps(List.of("198.51.100.22"));

        UrlscanResultResponse scanResult = UrlscanResultResponse.builder()
                .page(page)
                .task(task)
                .lists(lists)
                .build();

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andExpect(header("API-Key", TEST_API_KEY))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andExpect(header("API-Key", TEST_API_KEY))
                .andRespond(withSuccess(objectMapper.writeValueAsString(scanResult), MediaType.APPLICATION_JSON));

        ThreatIntelligenceResult result = service.analyzeUrl("https://suspicious-test.example.com");

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.getScanId()).isEqualTo(testUuid);
        assertThat(result.getPageTitle()).isEqualTo("Phishing Login Page");
        assertThat(result.getFinalUrl()).isEqualTo("https://suspicious-test.example.com/login");
        assertThat(result.isScreenshotAvailable()).isTrue();
        assertThat(result.getContactedDomains()).contains("stealer-backend.xyz");
        assertThat(result.getContactedIps()).contains("198.51.100.22");
    }

    @Test
    @DisplayName("2. Polling: 404 in progress followed by successful 200 completion")
    void test404PollingThenSuccess() throws Exception {
        String testUuid = "uuid-404-then-success";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .build();

        UrlscanResultResponse scanResult = UrlscanResultResponse.builder()
                .page(new UrlscanResultResponse.Page())
                .build();

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        // 1st poll returns 404 (scan still in progress on urlscan.io)
        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        // 2nd poll returns 200 (finished)
        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(scanResult), MediaType.APPLICATION_JSON));

        ThreatIntelligenceResult result = service.analyzeUrl("https://delayed-target.example.com");

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.getScanId()).isEqualTo(testUuid);
    }

    @Test
    @DisplayName("3. Polling timeout: 404 until max attempts exceeded")
    void test404UntilPollingTimeout() throws Exception {
        String testUuid = "uuid-timeout";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .build();

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        // Returns 404 for all attempts (maxAttempts = 3)
        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        ThreatIntelligenceResult result = service.analyzeUrl("https://stuck-scan.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).contains("still processing or polling timeout was exceeded");
    }

    @Test
    @DisplayName("4. Scan result deleted or expired (HTTP 410 Gone)")
    void test410ResultUnavailable() throws Exception {
        String testUuid = "uuid-expired";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .build();

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withStatus(HttpStatus.GONE));

        ThreatIntelligenceResult result = service.analyzeUrl("https://expired-scan.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).contains("HTTP 410");
    }

    @Test
    @DisplayName("5. Provider rate limit on submission (HTTP 429)")
    void test429RateLimit() {
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        ThreatIntelligenceResult result = service.analyzeUrl("https://rate-limited.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).contains("rate limit exceeded");
    }

    @Test
    @DisplayName("6. Provider server error (HTTP 500)")
    void test5xxProviderFailure() {
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        ThreatIntelligenceResult result = service.analyzeUrl("https://server-error.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).contains("server error (HTTP 500)");
    }

    @Test
    @DisplayName("7. Malformed provider response")
    void testMalformedProviderResponse() {
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess("{ not valid json }", MediaType.APPLICATION_JSON));

        ThreatIntelligenceResult result = service.analyzeUrl("https://malformed.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).contains("Unexpected response from urlscan.io");
    }

    @Test
    @DisplayName("8. Missing optional JSON fields handled safely")
    void testMissingOptionalFields() throws Exception {
        String testUuid = "uuid-sparse-data";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .build();

        // Empty result payload with null page, task, lists, verdicts
        UrlscanResultResponse sparseResult = new UrlscanResultResponse();

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(sparseResult), MediaType.APPLICATION_JSON));

        ThreatIntelligenceResult result = service.analyzeUrl("https://sparse.example.com");

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.getScanId()).isEqualTo(testUuid);
        assertThat(result.getPageTitle()).isNull();
        assertThat(result.isScreenshotAvailable()).isFalse();
        assertThat(result.getContactedDomains()).isEmpty();
        assertThat(result.getContactedIps()).isEmpty();
    }

    @Test
    @DisplayName("9. Invalid URL schemes rejected before network submission")
    void testInvalidUrl() {
        List<String> invalidUrls = List.of(
                "file:///etc/passwd",
                "javascript:alert(1)",
                "ftp://ftp.example.com",
                "not-a-valid-url",
                ""
        );

        for (String invalidUrl : invalidUrls) {
            ThreatIntelligenceResult result = service.analyzeUrl(invalidUrl);
            assertThat(result.isSuccessful()).isFalse();
            assertThat(result.getErrorMessage()).containsAnyOf("scheme", "cannot be null or empty", "Malformed");
        }
    }

    @Test
    @DisplayName("10. API key is never exposed in error messages")
    void testApiKeyNotExposedInErrors() {
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        ThreatIntelligenceResult result = service.analyzeUrl("https://secret-leak-test.example.com");

        assertThat(result.isSuccessful()).isFalse();
        assertThat(result.getErrorMessage()).doesNotContain(TEST_API_KEY);
    }

    @Test
    @DisplayName("11. Caffeine cache prevents duplicate scans of the same normalized URL")
    void testCacheHitPreventsRepeatedScans() throws Exception {
        String testUuid = "uuid-cache-test";
        UrlscanSubmitResponse submitResp = UrlscanSubmitResponse.builder()
                .uuid(testUuid)
                .build();

        UrlscanResultResponse.Page page = new UrlscanResultResponse.Page();
        page.setUrl("https://cached-test.example.com/login");
        page.setStatus(200);

        UrlscanResultResponse scanResult = UrlscanResultResponse.builder()
                .page(page)
                .build();

        // Expect ONLY ONE network call to scan and result endpoints
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(submitResp), MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://urlscan.io/api/v1/result/" + testUuid + "/"))
                .andRespond(withSuccess(objectMapper.writeValueAsString(scanResult), MediaType.APPLICATION_JSON));

        // 1st call executes network scan
        ThreatIntelligenceResult first = service.analyzeUrl("https://cached-test.example.com/login");
        assertThat(first.isSuccessful()).isTrue();
        assertThat(first.getScanId()).isEqualTo(testUuid);

        // 2nd call should be served directly from Caffeine cache (no additional mock server expectation needed)
        ThreatIntelligenceResult second = service.analyzeUrl("https://cached-test.example.com/login");
        assertThat(second.isSuccessful()).isTrue();
        assertThat(second.getScanId()).isEqualTo(testUuid);

        mockServer.verify();
    }

    @Test
    @DisplayName("12. Provider failure is not cached as safe result")
    void testProviderFailureNotCached() throws Exception {
        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mockServer.expect(requestTo("https://urlscan.io/api/v1/scan"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        ThreatIntelligenceResult failedResult = service.analyzeUrl("https://failed-cache-test.com");
        assertThat(failedResult.isSuccessful()).isFalse();

        ThreatIntelligenceResult secondResult = service.analyzeUrl("https://failed-cache-test.com");
        assertThat(secondResult.isSuccessful()).isFalse();

        mockServer.verify();
    }
}
