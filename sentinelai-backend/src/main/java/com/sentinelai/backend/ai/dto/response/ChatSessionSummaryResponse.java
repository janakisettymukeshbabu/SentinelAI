package com.sentinelai.backend.ai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lightweight projection of a session for {@code GET /sessions} (the
 * "Recent Sessions" list) - omits the full message array, which
 * {@link ChatSessionResponse} carries for the detail view.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ChatSessionSummary")
public class ChatSessionSummaryResponse {

    private String id;
    private String title;
    private int messageCount;
    private String createdAt;
    private String lastMessageAt;
}
