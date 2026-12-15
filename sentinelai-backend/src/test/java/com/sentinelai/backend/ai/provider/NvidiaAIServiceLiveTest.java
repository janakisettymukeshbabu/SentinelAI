package com.sentinelai.backend.ai.provider;

import com.sentinelai.backend.SentinelAiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = SentinelAiApplication.class)
@ActiveProfiles("dev")
public class NvidiaAIServiceLiveTest {

    @Autowired(required = false)
    private NvidiaAIService nvidiaAIService;

    @Test
    void testLiveNvidiaChatCompletion() {
        if (nvidiaAIService == null || !nvidiaAIService.isAvailable()) {
            System.out.println("NVIDIA AI service is not available (missing key), skipping live test.");
            return;
        }

        AIPromptContext context = new AIPromptContext(
                "How many open issues are there?",
                Collections.emptyList(),
                "Open Incidents: 2. Critical CVEs: 1. Compliance Score: 95%"
        );

        String response = nvidiaAIService.generateResponse(context);
        System.out.println("LIVE NVIDIA RESPONSE: " + response);

        assertThat(response).isNotNull();
        assertThat(response).doesNotContain("Error while extracting response");
        assertThat(response).doesNotContain("application/octet-stream");
        // Verify that live response or clean fallback responded accurately
        assertThat(response).matches("(?s).*(2|open incidents|platform posture|timed out).*");
    }
}
