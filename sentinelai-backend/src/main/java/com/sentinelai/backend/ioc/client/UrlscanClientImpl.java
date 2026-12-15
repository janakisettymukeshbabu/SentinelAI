package com.sentinelai.backend.ioc.client;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.ioc.client.dto.UrlscanResultResponse;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitRequest;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitResponse;
import com.sentinelai.backend.ioc.config.UrlscanProperties;
import com.sentinelai.backend.ioc.exception.ProviderRateLimitException;
import com.sentinelai.backend.ioc.exception.ProviderResultUnavailableException;
import com.sentinelai.backend.ioc.exception.ProviderTimeoutException;
import com.sentinelai.backend.ioc.exception.ProviderUnavailableException;
import com.sentinelai.backend.ioc.exception.UnexpectedProviderResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

/**
 * Production implementation of {@link UrlscanClient}.
 * Connects securely to urlscan.io API without exposing keys to clients or logs.
 */
@Component
public class UrlscanClientImpl implements UrlscanClient {

    private static final Logger log = LoggerFactory.getLogger(UrlscanClientImpl.class);
    private static final String API_KEY_HEADER = "API-Key";

    private final UrlscanProperties properties;
    private final RestClient restClient;

    public UrlscanClientImpl(UrlscanProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
    }

    private String getApiBase() {
        String base = (properties.getBaseUrl() != null && !properties.getBaseUrl().isBlank())
                ? properties.getBaseUrl().trim().replaceAll("/+$", "")
                : "https://urlscan.io";
        if (!base.endsWith("/api/v1")) {
            base += "/api/v1";
        }
        return base;
    }

    @Override
    public boolean isConfigured() {
        return properties.isEnabled()
                && properties.getApiKey() != null
                && !properties.getApiKey().isBlank()
                && !"change-me".equalsIgnoreCase(properties.getApiKey().trim());
    }

    @Override
    public UrlscanSubmitResponse submitScan(String url, String visibility) {
        if (!isConfigured()) {
            throw new IllegalStateException("urlscan.io integration is not configured. Please provide URLSCAN_API_KEY in environment variables.");
        }

        String effectiveVisibility = (visibility != null && !visibility.isBlank())
                ? visibility
                : properties.getVisibility();

        UrlscanSubmitRequest request = UrlscanSubmitRequest.builder()
                .url(url)
                .visibility(effectiveVisibility)
                .build();

        try {
            log.info("Submitting scan request to urlscan.io with visibility: {}", effectiveVisibility);
            UrlscanSubmitResponse response = restClient.post()
                    .uri(getApiBase() + "/scan")
                    .header(API_KEY_HEADER, properties.getApiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(UrlscanSubmitResponse.class);

            if (response == null || response.getUuid() == null) {
                throw new UnexpectedProviderResponseException("urlscan.io returned an empty scan submission response or missing UUID.");
            }
            return response;

        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("urlscan.io submission rate limit exceeded: {}", e.getMessage());
            throw new ProviderRateLimitException("urlscan.io provider rate limit exceeded. Please try again later.");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            log.error("urlscan.io authentication error: {}", e.getStatusCode());
            throw new IllegalStateException("urlscan.io authentication failed. Please verify the URLSCAN_API_KEY configuration.");
        } catch (HttpClientErrorException.BadRequest e) {
            log.warn("urlscan.io rejected submission target: {}", e.getResponseBodyAsString());
            throw new BadRequestException("urlscan.io rejected the submitted target URL: " + e.getStatusText());
        } catch (HttpServerErrorException e) {
            log.error("urlscan.io server error during scan submission: {}", e.getStatusCode());
            throw new ProviderUnavailableException("urlscan.io provider encountered a server error (HTTP " + e.getStatusCode().value() + ").");
        } catch (ResourceAccessException e) {
            log.error("urlscan.io connection error/timeout during scan submission: {}", e.getMessage());
            throw new ProviderUnavailableException("Connection to urlscan.io timed out or failed.", e);
        } catch (RestClientException e) {
            log.error("Unexpected error during urlscan.io submission: {}", e.getMessage());
            throw new UnexpectedProviderResponseException("Unexpected response from urlscan.io during scan submission.", e);
        }
    }

    @Override
    public Optional<UrlscanResultResponse> getScanResult(String uuid) {
        if (!isConfigured()) {
            throw new IllegalStateException("urlscan.io integration is not configured. Please provide URLSCAN_API_KEY in environment variables.");
        }

        try {
            UrlscanResultResponse response = restClient.get()
                    .uri(getApiBase() + "/result/{uuid}/", uuid)
                    .header(API_KEY_HEADER, properties.getApiKey())
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (req, res) -> {
                        // 404 indicates the scan task is still in progress on urlscan.io
                        log.debug("urlscan.io scan {} is still processing (HTTP 404 received)", uuid);
                    })
                    .body(UrlscanResultResponse.class);

            return Optional.ofNullable(response);

        } catch (HttpClientErrorException.NotFound e) {
            log.debug("urlscan.io scan {} still in progress (HTTP 404)", uuid);
            return Optional.empty();
        } catch (HttpClientErrorException.Gone e) {
            log.warn("urlscan.io scan {} result is gone/unavailable (HTTP 410)", uuid);
            throw new ProviderResultUnavailableException("urlscan.io scan result for " + uuid + " is unavailable or has expired (HTTP 410).");
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("urlscan.io rate limit exceeded when fetching result for {}", uuid);
            throw new ProviderRateLimitException("urlscan.io rate limit reached while polling scan result. Please retry later.");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            log.error("urlscan.io authentication error when polling scan {}", uuid);
            throw new IllegalStateException("urlscan.io authentication failed. Check API key.");
        } catch (HttpServerErrorException e) {
            log.error("urlscan.io server error polling {}: {}", uuid, e.getStatusCode());
            throw new ProviderUnavailableException("urlscan.io provider encountered a server error (HTTP " + e.getStatusCode().value() + ").");
        } catch (ResourceAccessException e) {
            log.error("urlscan.io connection timeout for {}: {}", uuid, e.getMessage());
            throw new ProviderUnavailableException("Connection to urlscan.io timed out while polling scan result.", e);
        } catch (RestClientException e) {
            log.error("Unexpected error retrieving urlscan.io scan {}: {}", uuid, e.getMessage());
            throw new UnexpectedProviderResponseException("Unexpected response from urlscan.io while retrieving scan result.", e);
        }
    }

    @Override
    public UrlscanResultResponse pollScanResult(String uuid) {
        long timeoutMs = properties.getPollTimeoutSeconds() * 1000L;
        long currentInterval = properties.getInitialDelayMs() > 0 ? properties.getInitialDelayMs() : properties.getPollIntervalMs();
        long maxInterval = properties.getMaxDelayMs() > 0 ? properties.getMaxDelayMs() : 10000L;
        int maxAttempts = properties.getMaxAttempts() > 0 ? properties.getMaxAttempts() : 10;
        long startTime = System.currentTimeMillis();
        int attempts = 0;

        log.info("Polling urlscan.io result for uuid {} (timeout: {}s, maxAttempts: {}, initialInterval: {}ms)",
                uuid, properties.getPollTimeoutSeconds(), maxAttempts, currentInterval);

        while ((System.currentTimeMillis() - startTime < timeoutMs) && attempts < maxAttempts) {
            attempts++;
            Optional<UrlscanResultResponse> result = getScanResult(uuid);
            if (result.isPresent()) {
                log.info("urlscan.io scan {} completed successfully after {} attempt(s)", uuid, attempts);
                return result.get();
            }

            try {
                Thread.sleep(currentInterval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Threat intelligence investigation polling was interrupted.");
            }

            currentInterval = Math.min((long) (currentInterval * 1.5), maxInterval);
        }

        log.warn("urlscan.io scan {} polling timed out (attempts: {}, elapsedMs: {})",
                uuid, attempts, System.currentTimeMillis() - startTime);
        throw new ProviderTimeoutException("urlscan.io scan " + uuid + " is still processing or polling timeout was exceeded.");
    }
}
