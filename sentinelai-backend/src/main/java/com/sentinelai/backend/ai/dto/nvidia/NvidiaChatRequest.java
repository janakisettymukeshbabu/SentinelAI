package com.sentinelai.backend.ai.dto.nvidia;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public record NvidiaChatRequest(
        String model,
        List<NvidiaMessage> messages,
        Double temperature,
        @JsonProperty("top_p") Double topP,
        @JsonProperty("max_tokens") Integer maxTokens,
        @JsonProperty("chat_template_kwargs") Map<String, Object> chatTemplateKwargs,
        Boolean stream
) {}
