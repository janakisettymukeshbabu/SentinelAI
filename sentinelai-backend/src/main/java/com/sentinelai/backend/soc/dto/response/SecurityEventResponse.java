package com.sentinelai.backend.soc.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SecurityEvent")
public class SecurityEventResponse {

    private String id;
    private String sourceIp;
    private String threatType;
    private String target;
    private String severity;
    private String status;
    private String description;
    private String detectedAt;
    private String resolvedAt;
    private String relatedIncidentId;
    private String assignedTo;
    private List<String> tags;
    private String rawData;
}
