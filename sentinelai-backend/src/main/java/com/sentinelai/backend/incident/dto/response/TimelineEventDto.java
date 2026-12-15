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
@Schema(name = "TimelineEvent")
public class TimelineEventDto {

    private String id;
    private String timestamp;
    private String title;
    private String description;
    private String type;
    private String user;
}
