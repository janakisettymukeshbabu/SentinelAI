package com.sentinelai.backend.ioc;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.ioc.service.IocUrlValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class IocUrlValidatorTest {

    private IocUrlValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IocUrlValidator();
    }

    @Test
    @DisplayName("Valid HTTP and HTTPS URLs normalize correctly")
    void testValidUrls() {
        assertEquals("https://example.com/", validator.validateAndNormalizeUrl("https://example.com"));
        assertEquals("http://phishing-site.test/login?id=123", validator.validateAndNormalizeUrl("http://phishing-site.test/login?id=123"));
        assertEquals("https://subdomain.target.org/path/to/page", validator.validateAndNormalizeUrl("  HTTPS://SUBDOMAIN.TARGET.ORG/path/to/page  "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "not-a-url",
            "://missing-scheme.com",
            "ftp://files.example.com/malware.exe",
            "file:///etc/passwd",
            "javascript:alert(1)",
            "data:text/html,<html>test</html>",
            "gopher://evil.com"
    })
    @DisplayName("Malformed, non-HTTP, and scheme-less inputs are rejected")
    void testInvalidAndNonHttpUrls(String invalidUrl) {
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalizeUrl(invalidUrl));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost/admin",
            "https://localhost:8080/api",
            "http://test.localhost",
            "http://internal.local",
            "http://service.internal",
            "http://127.0.0.1/status",
            "http://127.0.0.2:9000",
            "http://0.0.0.0/",
            "http://10.0.0.1/config",
            "https://192.168.1.1/router",
            "http://172.16.0.1/",
            "http://172.31.255.255/",
            "http://169.254.169.254/latest/meta-data/"
    })
    @DisplayName("SSRF targets (localhost, private RFC1918, cloud metadata) are rejected")
    void testSsrfProtection(String ssrfUrl) {
        assertThrows(BadRequestException.class, () -> validator.validateAndNormalizeUrl(ssrfUrl));
    }
}
