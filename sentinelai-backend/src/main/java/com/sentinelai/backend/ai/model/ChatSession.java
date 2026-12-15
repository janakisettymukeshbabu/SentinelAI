package com.sentinelai.backend.ai.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The persisted AI Copilot conversation thread. Mirrors the frontend's
 * {@code AIAssistantPage.tsx}/{@code AIInsightPanel.tsx} chat concept, using
 * the shared {@code ChatMessage} type from {@code common.types.ts} for each
 * entry. {@code createdAt} (from {@link BaseEntity}) is the session's start
 * time; {@link #lastMessageAt} tracks the most recent activity for sorting
 * the "Recent Sessions" list.
 *
 * <p><strong>No LLM is called anywhere in this module</strong> - see
 * {@code com.sentinelai.backend.ai.provider.AIService}'s Javadoc for the
 * isolation boundary. This entity and everything around it (persistence,
 * ownership, search, statistics) is fully real and functional regardless of
 * whether a provider is ever connected.</p>
 */
@Document(collection = "chat_sessions")
@CompoundIndexes({
        @CompoundIndex(name = "userId_lastMessageAt_idx", def = "{'userId': 1, 'lastMessageAt': -1}")
})
@Getter
@Setter
public class ChatSession extends BaseEntity {

    @Indexed
    private String userId;

    /** Derived from the first user message - see {@code ChatServiceImpl.deriveTitle}. */
    private String title;

    private List<ChatMessageEntry> messages = new ArrayList<>();

    private Instant lastMessageAt;
}
