package com.sentinelai.backend.ai.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "SendChatMessageRequest")
public class SendChatMessageRequest {

    @NotBlank(message = "Message content is required")
    @Size(max = 8000, message = "Message content must be at most 8000 characters")
    private String content;
}
