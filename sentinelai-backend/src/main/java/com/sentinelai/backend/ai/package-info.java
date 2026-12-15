/**
 * Module 12 - AI Copilot: chat session persistence, ownership, search, and
 * statistics, kept completely isolated from any language model provider
 * behind the {@link com.sentinelai.backend.ai.provider.AIService} interface.
 *
 * <p><strong>No LLM is integrated anywhere in this codebase.</strong> The
 * only bean implementing {@code AIService} is
 * {@link com.sentinelai.backend.ai.provider.NoOpAIService}. Connecting a
 * real provider (Gemini, OpenAI, Ollama) later means writing one new
 * {@code @Service} implementing {@code AIService} - {@code ChatServiceImpl},
 * every DTO, the controller, and every other module in this codebase need
 * no changes. This isolation was a requirement set at the very start of
 * this project and is honored exactly as specified.</p>
 *
 * <p>{@code securityContextSummary} passed to {@code AIService} is real,
 * live-computed platform posture from Module 7's {@code DashboardService} -
 * this module's "integration with all previous modules".</p>
 */
package com.sentinelai.backend.ai;
