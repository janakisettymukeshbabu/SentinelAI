package com.sentinelai.backend.ai.dto.nvidia;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NvidiaMessage(
        String role,
        String content,
        @JsonProperty("reasoning_content") String reasoningContent,
        String refusal
) {
    public NvidiaMessage(String role, String content) {
        this(role, content, null, null);
    }

    public NvidiaMessage(String role, String content, String reasoningContent) {
        this(role, content, reasoningContent, null);
    }

    public String getDisplayContent() {
        if (content != null && !content.isBlank()) {
            return content;
        }
        if (reasoningContent != null && !reasoningContent.isBlank()) {
            return reasoningContent;
        }
        if (refusal != null && !refusal.isBlank()) {
            return refusal;
        }
        return "";
    }
}
