package com.sentinelai.backend.ioc;

import com.sentinelai.backend.ioc.config.UrlscanProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrlscanPropertiesTest {

    @Test
    @DisplayName("UrlscanProperties default values and setters work correctly")
    void testUrlscanPropertiesDefaults() {
        UrlscanProperties props = new UrlscanProperties();

        assertTrue(props.isEnabled());
        assertEquals("https://urlscan.io/api/v1", props.getBaseUrl());
        assertEquals(3000L, props.getPollIntervalMs());
        assertEquals(30L, props.getPollTimeoutSeconds());
        assertEquals("unlisted", props.getVisibility());
        assertNull(props.getApiKey());

        props.setEnabled(false);
        props.setApiKey("test-key");
        props.setBaseUrl("https://custom.urlscan.io/api/v1");
        props.setPollIntervalMs(5000L);
        props.setPollTimeoutSeconds(45L);
        props.setVisibility("public");

        assertFalse(props.isEnabled());
        assertEquals("test-key", props.getApiKey());
        assertEquals("https://custom.urlscan.io/api/v1", props.getBaseUrl());
        assertEquals(5000L, props.getPollIntervalMs());
        assertEquals(45L, props.getPollTimeoutSeconds());
        assertEquals("public", props.getVisibility());
    }
}
