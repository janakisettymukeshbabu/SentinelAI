package com.sentinelai.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * SentinelAI - AI-Powered Cybersecurity Risk Assessment &amp; Compliance Platform.
 *
 * <p>Backend entry point. Business functionality is organized as a modular
 * monolith, package-by-feature, under {@code com.sentinelai.backend.*}.
 * Cross-cutting concerns (security scaffold, exception handling, response
 * envelope, Mongo/OpenAPI configuration, shared utilities) live under
 * {@code com.sentinelai.backend.common}.</p>
 */
@SpringBootApplication
@EnableMongoAuditing(auditorAwareRef = "auditorAware")
public class SentinelAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(SentinelAiApplication.class, args);
    }
}
