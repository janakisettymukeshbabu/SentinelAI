package com.sentinelai.backend.ai.mapper;

import com.sentinelai.backend.ai.dto.response.ChatMessageResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionSummaryResponse;
import com.sentinelai.backend.ai.model.ChatMessageEntry;
import com.sentinelai.backend.ai.model.ChatSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Maps the persisted {@link ChatSession} (and its embedded
 * {@link ChatMessageEntry}) to the frontend-facing DTOs. Fully
 * self-contained - no external service lookups are needed.
 */
@Mapper(componentModel = "spring")
public interface ChatSessionMapper {

    @Mapping(target = "createdAt", expression = "java(session.getCreatedAt() == null ? null : session.getCreatedAt().toString())")
    @Mapping(target = "lastMessageAt", expression = "java(session.getLastMessageAt() == null ? null : session.getLastMessageAt().toString())")
    @Mapping(target = "messages", source = "messages")
    ChatSessionResponse toResponse(ChatSession session);

    @Mapping(target = "role", expression = "java(entry.getRole() == null ? null : entry.getRole().getValue())")
    @Mapping(target = "timestamp", expression = "java(entry.getTimestamp() == null ? null : entry.getTimestamp().toString())")
    ChatMessageResponse toMessageResponse(ChatMessageEntry entry);

    @Mapping(target = "messageCount", expression = "java(session.getMessages() == null ? 0 : session.getMessages().size())")
    @Mapping(target = "createdAt", expression = "java(session.getCreatedAt() == null ? null : session.getCreatedAt().toString())")
    @Mapping(target = "lastMessageAt", expression = "java(session.getLastMessageAt() == null ? null : session.getLastMessageAt().toString())")
    ChatSessionSummaryResponse toSummary(ChatSession session);
}
