package com.sentinelai.backend.ai.repository;

import com.sentinelai.backend.ai.model.ChatSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface ChatSessionRepositoryCustom {

    /** Sessions owned by {@code userId}, optionally filtered by a free-text search over title/message content. */
    Page<ChatSession> search(String userId, String searchText, Pageable pageable);

    /** Total message count across every non-deleted session (all users). */
    long countAllMessages();

    /** Count of non-deleted sessions with {@code createdAt >= since}. */
    long countSessionsSince(Instant since);
}
