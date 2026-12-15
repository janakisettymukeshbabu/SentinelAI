package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "IncidentNote")
public class IncidentNoteDto {

    private String id;
    private String content;
    private IncidentUserDto author;
    private String createdAt;
    private boolean isInternal;
}
