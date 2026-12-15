package com.sentinelai.backend.ai.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code ChatMessage} exactly (see {@code src/types/common.types.ts}).
 * Stored inline within {@code ChatSession.messages}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageEntry {

    private String id;
    private MessageRole role;
    private String content;
    private Instant timestamp;
}
