package com.sentinelai.backend.ai.dto.nvidia;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NvidiaChatResponse(
        List<NvidiaChoice> choices
) {}
