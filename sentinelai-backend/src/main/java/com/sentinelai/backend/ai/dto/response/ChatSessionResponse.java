package com.sentinelai.backend.ai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Full detail of one chat session, including every message. Returned by
 * {@code GET /{id}} and as the result of sending a message
 * ({@code POST /{id}/messages}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ChatSession")
public class ChatSessionResponse {

    private String id;
    private String title;
    private List<ChatMessageResponse> messages;
    private String createdAt;
    private String lastMessageAt;
}
