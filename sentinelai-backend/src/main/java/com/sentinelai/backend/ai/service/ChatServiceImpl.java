package com.sentinelai.backend.ai.service;

import com.sentinelai.backend.ai.dto.request.SendChatMessageRequest;
import com.sentinelai.backend.ai.dto.response.AICopilotStatisticsResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionSummaryResponse;
import com.sentinelai.backend.ai.mapper.ChatSessionMapper;
import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.model.ChatSession;
import com.sentinelai.backend.ai.model.MessageRole;
import com.sentinelai.backend.ai.provider.AIPromptContext;
import com.sentinelai.backend.ai.provider.AIService;
import com.sentinelai.backend.ai.repository.ChatSessionRepository;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.dashboard.dto.response.KpiMetricResponse;
import com.sentinelai.backend.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Default {@link ChatService} implementation.
 *
 * <p><strong>No LLM is called here</strong> - {@link #sendMessage} delegates
 * response generation entirely to the injected {@link AIService}, which
 * today is only ever {@code NoOpAIService}. Everything else - session
 * ownership, persistence, title derivation, search, and statistics - is
 * fully real and independent of whether a provider is ever connected.</p>
 *
 * <p>{@code securityContextSummary} passed into {@link AIPromptContext} is
 * built from {@code DashboardService.getKpiMetrics()} (Module 7) - real,
 * live-computed platform posture, reused rather than re-derived.</p>
 */
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final int TITLE_MAX_LENGTH = 60;

    private final ChatSessionRepository chatSessionRepository;
    private final ChatSessionMapper chatSessionMapper;
    private final AIService aiService;
    private final DashboardService dashboardService;

    @Override
    @Auditable(action = "AI_CHAT_MESSAGE_SENT", entityType = "ChatSession")
    public ChatSessionResponse sendMessage(String sessionId, SendChatMessageRequest request, String userId) {
        ChatSession session = (sessionId == null || sessionId.isBlank())
                ? newSession(userId)
                : findOwnedOrThrow(sessionId, userId);

        Instant now = Instant.now();
        List<ChatMessageEntry> priorHistory = List.copyOf(session.getMessages());

        ChatMessageEntry userMessage = ChatMessageEntry.builder()
                .id(UUID.randomUUID().toString())
                .role(MessageRole.USER)
                .content(request.getContent())
                .timestamp(now)
                .build();
        session.getMessages().add(userMessage);

        if (session.getTitle() == null) {
            session.setTitle(deriveTitle(request.getContent()));
        }

        AIPromptContext context = new AIPromptContext(request.getContent(), priorHistory, buildSecurityContextSummary());
        String assistantReply = aiService.generateResponse(context);

        ChatMessageEntry assistantMessage = ChatMessageEntry.builder()
                .id(UUID.randomUUID().toString())
                .role(MessageRole.ASSISTANT)
                .content(assistantReply)
                .timestamp(Instant.now())
                .build();
        session.getMessages().add(assistantMessage);
        session.setLastMessageAt(assistantMessage.getTimestamp());

        ChatSession saved = chatSessionRepository.save(session);
        return chatSessionMapper.toResponse(saved);
    }

    @Override
    public ChatSessionResponse getSession(String sessionId, String userId) {
        return chatSessionMapper.toResponse(findOwnedOrThrow(sessionId, userId));
    }

    @Override
    public Page<ChatSessionSummaryResponse> listSessions(String userId, String search, Pageable pageable) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search;
        Page<ChatSession> page = chatSessionRepository.search(userId, normalizedSearch, pageable);
        return page.map(chatSessionMapper::toSummary);
    }

    @Override
    @Auditable(action = "AI_CHAT_SESSION_DELETED", entityType = "ChatSession")
    public void deleteSession(String sessionId, String userId) {
        ChatSession session = findOwnedOrThrow(sessionId, userId);
        session.setDeleted(true);
        chatSessionRepository.save(session);
    }

    @Override
    public AICopilotStatisticsResponse getStats() {
        long totalSessions = chatSessionRepository.countByDeletedFalse();
        long totalMessages = chatSessionRepository.countAllMessages();
        long sessionsToday = chatSessionRepository.countSessionsSince(Instant.now().truncatedTo(ChronoUnit.DAYS));

        return AICopilotStatisticsResponse.builder()
                .totalSessions(totalSessions)
                .totalMessages(totalMessages)
                .sessionsToday(sessionsToday)
                .providerAvailable(aiService.isAvailable())
                .providerName(aiService.providerName())
                .build();
    }

    // --- helpers ---

    private ChatSession newSession(String userId) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        return session;
    }

    /**
     * A session belonging to a different user is treated as not found
     * (404), not forbidden (403) - avoids confirming to a caller that a
     * given session id exists at all, same information-leakage avoidance
     * already applied by {@code AuthServiceImpl.forgotPassword}.
     */
    private ChatSession findOwnedOrThrow(String sessionId, String userId) {
        ChatSession session = chatSessionRepository.findByIdAndDeletedFalse(sessionId)
                .orElseThrow(() -> ResourceNotFoundException.of("ChatSession", sessionId));
        if (!session.getUserId().equals(userId)) {
            throw ResourceNotFoundException.of("ChatSession", sessionId);
        }
        return session;
    }

    private String deriveTitle(String firstMessageContent) {
        String trimmed = firstMessageContent.trim().replaceAll("\\s+", " ");
        if (trimmed.length() <= TITLE_MAX_LENGTH) {
            return trimmed;
        }
        return trimmed.substring(0, TITLE_MAX_LENGTH - 1) + "\u2026";
    }

    private String buildSecurityContextSummary() {
        List<KpiMetricResponse> kpis = dashboardService.getKpiMetrics();
        return kpis.stream()
                .map(kpi -> kpi.getLabel() + ": " + kpi.getValue())
                .collect(Collectors.joining(". "));
    }
}
