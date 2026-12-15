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
@Schema(name = "IncidentEvidence")
public class IncidentEvidenceDto {

    private String id;
    private String name;
    private String type;
    private long size;
    private String uploadedBy;
    private String uploadedAt;
    private String hash;
    private String url;
}
