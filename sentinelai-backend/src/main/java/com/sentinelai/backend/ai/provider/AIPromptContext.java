package com.sentinelai.backend.ai.provider;

import com.sentinelai.backend.ai.model.ChatMessageEntry;

import java.util.List;

/**
 * Everything an {@link AIService} implementation needs to produce a
 * response, gathered by {@code ChatServiceImpl} before calling out to
 * whichever provider is wired.
 *
 * <p>{@code securityContextSummary} is real, live-computed text (via
 * {@code DashboardService}, itself an aggregator over Asset, Incident,
 * Vulnerability, Risk, Compliance, and User data) - this is this module's
 * "integration with all previous modules": the grounding context a real
 * LLM provider would need as a system/context prompt, assembled now so no
 * interface change is needed when one is connected later.</p>
 *
 * @param userMessage the newly-sent user message content
 * @param history     prior messages in the session, oldest first (may be empty for a new session)
 * @param securityContextSummary a short, real, plain-text snapshot of current platform posture
 */
public record AIPromptContext(String userMessage, List<ChatMessageEntry> history, String securityContextSummary) {
}
