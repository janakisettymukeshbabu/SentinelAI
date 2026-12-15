package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code Incident} exactly (see
 * {@code src/types/incident.types.ts}), plus one additional field
 * ({@code priority}) not present on the frontend type - see
 * {@code IncidentPriority}'s Javadoc for why this is safe to add.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "Incident")
public class IncidentResponse {

    private String id;
    private String title;
    private String description;
    private String severity;
    private String status;
    private String category;
    private String priority;
    private String reporterId;
    private String assigneeId;
    private IncidentUserDto assignee;
    private IncidentUserDto reporter;
    private List<String> affectedAssets;
    private List<String> affectedSystems;
    private List<String> tags;
    private String createdAt;
    private String updatedAt;
    private String resolvedAt;
    private String closedAt;
    private String dueDate;
    private List<TimelineEventDto> timeline;
    private List<IncidentEvidenceDto> evidence;
    private List<IncidentNoteDto> notes;
    private IncidentMetricsDto metrics;
    private List<String> iocIndicators;
    private List<String> mitreTechniques;
}
