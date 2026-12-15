package com.sentinelai.backend.ai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code ChatMessage} exactly (see
 * {@code src/types/common.types.ts}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ChatMessage")
public class ChatMessageResponse {

    private String id;
    private String role;
    private String content;
    private String timestamp;
}
