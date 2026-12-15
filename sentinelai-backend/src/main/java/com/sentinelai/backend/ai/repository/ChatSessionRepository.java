package com.sentinelai.backend.ai.repository;

import com.sentinelai.backend.ai.model.ChatSession;
import com.sentinelai.backend.common.repository.BaseRepository;

public interface ChatSessionRepository extends BaseRepository<ChatSession>, ChatSessionRepositoryCustom {
}
