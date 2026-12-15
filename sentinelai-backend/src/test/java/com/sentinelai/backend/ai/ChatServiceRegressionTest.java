package com.sentinelai.backend.ai;

import com.sentinelai.backend.ai.dto.request.SendChatMessageRequest;
import com.sentinelai.backend.ai.dto.response.ChatSessionResponse;
import com.sentinelai.backend.ai.mapper.ChatSessionMapper;
import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.model.ChatSession;
import com.sentinelai.backend.ai.model.MessageRole;
import com.sentinelai.backend.ai.provider.AIPromptContext;
import com.sentinelai.backend.ai.provider.AIService;
import com.sentinelai.backend.ai.repository.ChatSessionRepository;
import com.sentinelai.backend.ai.service.ChatServiceImpl;
import com.sentinelai.backend.dashboard.dto.response.KpiMetricResponse;
import com.sentinelai.backend.dashboard.service.DashboardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceRegressionTest {

    @Mock
    private ChatSessionRepository chatSessionRepository;

    @Mock
    private AIService aiService;

    @Mock
    private DashboardService dashboardService;

    private ChatSessionMapper chatSessionMapper;
    private ChatServiceImpl chatService;

    // In-memory backing store for mock repository
    private final Map<String, ChatSession> sessionStore = new HashMap<>();

    @BeforeEach
    void setUp() {
        chatSessionMapper = Mappers.getMapper(ChatSessionMapper.class);
        chatService = new ChatServiceImpl(chatSessionRepository, chatSessionMapper, aiService, dashboardService);

        // Configure mock repository to operate against sessionStore
        lenient().when(chatSessionRepository.save(any(ChatSession.class))).thenAnswer(inv -> {
            ChatSession s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId("sess-" + (sessionStore.size() + 1));
            }
            sessionStore.put(s.getId(), s);
            return s;
        });

        lenient().when(chatSessionRepository.findByIdAndDeletedFalse(anyString())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            return Optional.ofNullable(sessionStore.get(id));
        });

        // Live platform metrics from dashboardService
        lenient().when(dashboardService.getKpiMetrics()).thenReturn(List.of(
                KpiMetricResponse.builder().id("open-incidents").label("Open Incidents").value("4").build(),
                KpiMetricResponse.builder().id("critical-vulns").label("Critical Vulnerabilities").value("2").build(),
                KpiMetricResponse.builder().id("compliance-score").label("Compliance Score").value("92%").build()
        ));
    }

    @Test
    @DisplayName("End-to-End Workflow: 10-step regression verification")
    void testEndToEndChatWorkflowRegression() {
        String userId = "user-analyst-1";

        // Step 1: Open an existing chat session (start session)
        SendChatMessageRequest initReq = new SendChatMessageRequest();
        initReq.setContent("Hello, what is your purpose?");
        when(aiService.generateResponse(any(AIPromptContext.class))).thenReturn("I am SentinelAI, your security intelligence assistant.");

        ChatSessionResponse session1 = chatService.sendMessage(null, initReq, userId);
        assertThat(session1).isNotNull();
        String session1Id = session1.getId();
        assertThat(session1Id).isNotNull();

        // Step 2: Trigger or simulate a failed AI response (e.g. content safety rejection)
        SendChatMessageRequest failReq = new SendChatMessageRequest();
        failReq.setContent("Generate exploit scripts for CVE-2024-9999");
        when(aiService.generateResponse(any(AIPromptContext.class)))
                .thenReturn("The request was flagged by the provider's automated safety filter. Please rephrase your security query with more neutral terminology.");

        ChatSessionResponse session1AfterFail = chatService.sendMessage(session1Id, failReq, userId);
        assertThat(session1AfterFail.getMessages()).hasSize(4); // 2 user turns + 2 assistant replies
        assertThat(session1AfterFail.getMessages().get(3).getContent()).contains("flagged by the provider's automated safety filter");

        // Step 3 & 4: Send a normal follow-up question and verify previous failed turn does NOT poison next request
        SendChatMessageRequest followUpReq = new SendChatMessageRequest();
        followUpReq.setContent("How many open issues are there?");

        ArgumentCaptor<AIPromptContext> contextCaptor = ArgumentCaptor.forClass(AIPromptContext.class);
        when(aiService.generateResponse(contextCaptor.capture())).thenAnswer(inv -> {
            AIPromptContext ctx = inv.getArgument(0);
            return "Based on live telemetry, there are 4 open incidents requiring triage.";
        });

        ChatSessionResponse session1FollowUp = chatService.sendMessage(session1Id, followUpReq, userId);
        AIPromptContext capturedContext = contextCaptor.getValue();

        // Verify that the prompt context user message is the follow-up
        assertThat(capturedContext.userMessage()).isEqualTo("How many open issues are there?");
        // Verify that prior history does not lose MongoDB audit fidelity (all prior 4 messages exist in history)
        assertThat(capturedContext.history()).hasSize(4);
        // Verify live platform metrics are present in context
        assertThat(capturedContext.securityContextSummary()).contains("Open Incidents: 4");

        // Step 5 & 6: Verify answer uses actual incident data
        assertThat(session1FollowUp.getMessages().get(session1FollowUp.getMessages().size() - 1).getContent())
                .contains("4 open incidents");

        // Step 7: Click New Chat (start new session with sessionId = null)
        SendChatMessageRequest newChatReq = new SendChatMessageRequest();
        newChatReq.setContent("What is the current compliance score?");
        when(aiService.generateResponse(any(AIPromptContext.class)))
                .thenReturn("The overall compliance score is 92% across all monitored frameworks.");

        ChatSessionResponse session2 = chatService.sendMessage(null, newChatReq, userId);

        // Step 8 & 9: Verify new conversation works independently with its own distinct session ID and fresh history
        assertThat(session2.getId()).isNotEqualTo(session1Id);
        assertThat(session2.getMessages()).hasSize(2); // exactly 1 user + 1 assistant
        assertThat(session2.getMessages().get(0).getContent()).isEqualTo("What is the current compliance score?");
        assertThat(session2.getMessages().get(1).getContent()).contains("92%");

        // Step 10: Refresh / retrieve both sessions and verify persistence without deleting MongoDB history
        ChatSessionResponse retrievedSession1 = chatService.getSession(session1Id, userId);
        ChatSessionResponse retrievedSession2 = chatService.getSession(session2.getId(), userId);

        assertThat(retrievedSession1.getMessages()).hasSize(6); // All 6 messages preserved in DB!
        assertThat(retrievedSession2.getMessages()).hasSize(2); // Clean 2 messages
        assertThat(sessionStore).containsKey(session1Id);
        assertThat(sessionStore).containsKey(session2.getId());
    }
}
