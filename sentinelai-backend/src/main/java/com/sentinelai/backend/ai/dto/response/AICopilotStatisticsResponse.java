package com.sentinelai.backend.ai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Real-computed usage statistics over persisted {@code ChatSession} records,
 * plus the current {@code AIService} provider's status - so a caller (or the
 * frontend) can tell at a glance whether responses are coming from a real
 * language model or the {@code NoOpAIService} scaffold.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AICopilotStatistics")
public class AICopilotStatisticsResponse {

    private long totalSessions;
    private long totalMessages;
    private long sessionsToday;
    private boolean providerAvailable;
    private String providerName;
}
