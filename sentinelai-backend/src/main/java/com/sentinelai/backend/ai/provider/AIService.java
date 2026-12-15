package com.sentinelai.backend.ai.provider;

/**
 * The single seam between the AI Copilot chat feature and any actual
 * language model provider. {@code ChatServiceImpl} depends only on this
 * interface - it never references a provider SDK, HTTP client, or API key
 * directly.
 *
 * <p><strong>No LLM is integrated in this module.</strong> The only bean
 * implementing this interface today is {@link NoOpAIService}, which never
 * calls out to any external service. Adding real intelligence later - a
 * Gemini, OpenAI, or Ollama adapter - means writing one new
 * {@code @Service}-annotated implementation of this interface (registered
 * as {@code @Primary} or selected via a Spring profile) and nothing else:
 * {@code ChatServiceImpl}, the controller, the DTOs, and every other module
 * in this codebase are completely unaffected.</p>
 */
public interface AIService {

    /**
     * Produces the assistant's reply to {@code context.userMessage()}.
     * Implementations must not throw for an unconfigured/unreachable
     * provider - return a clear, honest message instead (see
     * {@link NoOpAIService}) so the chat feature always completes a turn.
     */
    String generateResponse(AIPromptContext context);

    /** Whether this implementation is backed by a real, reachable provider. */
    boolean isAvailable();

    /** Short identifier for the active provider, e.g. {@code "none"}, {@code "gemini"}, {@code "openai"}, {@code "ollama"}. */
    String providerName();
}
