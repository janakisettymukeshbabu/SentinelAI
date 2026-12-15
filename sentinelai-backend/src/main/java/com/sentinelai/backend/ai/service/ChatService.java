package com.sentinelai.backend.ai.service;

import com.sentinelai.backend.ai.dto.request.SendChatMessageRequest;
import com.sentinelai.backend.ai.dto.response.AICopilotStatisticsResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ChatService {

    /**
     * Sends a message as {@code userId}. If {@code sessionId} is null, a new
     * session is created first. Appends the user message, generates the
     * assistant's reply via the configured {@code AIService}, appends that
     * too, and returns the full updated session.
     */
    ChatSessionResponse sendMessage(String sessionId, SendChatMessageRequest request, String userId);

    /** Ownership-checked - a session belonging to a different user is treated as not found. */
    ChatSessionResponse getSession(String sessionId, String userId);

    Page<ChatSessionSummaryResponse> listSessions(String userId, String search, Pageable pageable);

    void deleteSession(String sessionId, String userId);

    AICopilotStatisticsResponse getStats();
}
