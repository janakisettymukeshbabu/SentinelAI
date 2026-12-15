package com.sentinelai.backend.ai.dto.nvidia;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NvidiaChoice(
        NvidiaMessage message
) {}
