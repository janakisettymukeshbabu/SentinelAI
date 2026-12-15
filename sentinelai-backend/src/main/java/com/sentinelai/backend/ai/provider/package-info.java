/**
 * The {@code AIService} interface - the single seam between this module and
 * any actual language model provider - plus the {@code AIPromptContext}
 * record it receives and the {@code NoOpAIService} scaffold, the only
 * implementation registered today. See the package's own Javadoc
 * ({@code com.sentinelai.backend.ai}) for the full isolation rationale.
 */
package com.sentinelai.backend.ai.provider;
