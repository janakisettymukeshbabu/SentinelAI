package com.sentinelai.backend.auth;

import com.sentinelai.backend.SentinelAiApplication;
import com.sentinelai.backend.common.security.RateLimitingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = SentinelAiApplication.class)
@ActiveProfiles("dev")
class DistributedRateLimitingIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    @DisplayName("Rate limit state is enforced consistently across multiple application instances via MongoDB")
    void rateLimitingWorksAcrossMultipleInstances() {
        RateLimitingService instanceA = new RateLimitingService(true, mongoTemplate);
        RateLimitingService instanceB = new RateLimitingService(true, mongoTemplate);

        String testKey = "auth:10.0.0.99:/api/v1/auth/login:multi-instance-test";
        instanceA.reset(testKey);

        try {
            // 10 requests hit Instance A, 5 hit Instance B => total 15 allowed
            for (int i = 0; i < 10; i++) {
                assertTrue(instanceA.tryAcquire(testKey, 15), "Instance A request " + (i + 1) + " should succeed");
            }
            for (int i = 0; i < 5; i++) {
                assertTrue(instanceB.tryAcquire(testKey, 15), "Instance B request " + (i + 1) + " should succeed");
            }

            // 16th request on Instance B AND 17th on Instance A must both be blocked!
            assertFalse(instanceB.tryAcquire(testKey, 15), "16th request across cluster must be rate-limited on Instance B");
            assertFalse(instanceA.tryAcquire(testKey, 15), "17th request across cluster must be rate-limited on Instance A");
        } finally {
            instanceA.reset(testKey);
        }
    }
}
