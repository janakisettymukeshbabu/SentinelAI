package com.sentinelai.backend.ai.provider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/**
 * Module 12 scaffold implementation of {@link AIService}.
 *
 * <p><strong>No OTP-style shortcut is taken here</strong> - unlike
 * {@code NoOpMfaCodeVerifier} (which can safely always return {@code false}
 * since MFA is a security gate), a chat feature must still return
 * <em>something</em> to the user every turn. This implementation is honest
 * about what it is: it never fabricates analysis or pretends to understand
 * the request, it states plainly that no language model is connected, and
 * it surfaces the one piece of real information it has - the live
 * {@code securityContextSummary} gathered from other modules - so the
 * response is truthful and still minimally useful rather than an empty
 * placeholder.</p>
 */
@Component
@ConditionalOnMissingBean(value = AIService.class, ignored = NoOpAIService.class)
public class NoOpAIService implements AIService {

    @Override
    public String generateResponse(AIPromptContext context) {
        StringBuilder response = new StringBuilder();
        response.append("The AI Copilot is not yet connected to a language model provider, ")
                .append("so I can't analyze or answer \"")
                .append(context.userMessage())
                .append("\" narratively.");

        if (context.securityContextSummary() != null && !context.securityContextSummary().isBlank()) {
            response.append(" Here is what the platform can tell you from live data: ")
                    .append(context.securityContextSummary());
        }

        response.append(" To enable full conversational analysis, connect a real provider ")
                .append("(Gemini, OpenAI, or Ollama) behind the AIService interface.");

        return response.toString();
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String providerName() {
        return "none";
    }
}
