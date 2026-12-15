package com.sentinelai.backend.incident.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(name = "AddIncidentNoteRequest")
public class AddIncidentNoteRequest {
    @NotBlank(message = "Note content is required")
    private String content;
}
