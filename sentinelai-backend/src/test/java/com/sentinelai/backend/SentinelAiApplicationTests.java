package com.sentinelai.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies the full Spring context - Mongo config, security scaffold,
 * OpenAPI, Jackson, validation - wires up without error.
 *
 * <p>Requires a reachable MongoDB instance (see {@code application-dev.yml}).
 * Run {@code docker run -p 27017:27017 mongo} locally, or point
 * {@code MONGODB_URI} at any Mongo instance, before running this test.</p>
 */
@SpringBootTest
@ActiveProfiles("dev")
class SentinelAiApplicationTests {

    @Test
    void contextLoads() {
        // Intentionally empty: a successful context load is the assertion.
    }
}
