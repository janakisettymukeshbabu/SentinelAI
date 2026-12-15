package com.sentinelai.backend.ioc;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.ioc.client.UrlscanClientImpl;
import com.sentinelai.backend.ioc.config.UrlscanProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;

class UrlscanClientTest {

    @Test
    @DisplayName("UrlscanClient identifies unconfigured state when API key is null or empty")
    void testUnconfiguredState() {
        UrlscanProperties props = new UrlscanProperties();
        props.setApiKey(null);
        UrlscanClientImpl client = new UrlscanClientImpl(props, RestClient.builder());

        assertFalse(client.isConfigured());
        assertThrows(IllegalStateException.class, () -> client.submitScan("https://example.com", "unlisted"));
        assertThrows(IllegalStateException.class, () -> client.getScanResult("test-uuid"));
    }

    @Test
    @DisplayName("UrlscanClient identifies configured state when valid API key is present")
    void testConfiguredState() {
        UrlscanProperties props = new UrlscanProperties();
        props.setApiKey("some-real-looking-key-12345");
        UrlscanClientImpl client = new UrlscanClientImpl(props, RestClient.builder());

        assertTrue(client.isConfigured());
    }
}
