package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A lightweight projection of {@link IncidentResponse} - no nested
 * timeline/evidence/notes arrays, and the assignee reduced to a display name
 * rather than a full nested user.
 *
 * <p><strong>Not</strong> the return type of {@code GET /api/v1/incidents}:
 * the frontend's {@code IncidentsPage} renders full {@code Incident} objects
 * (including {@code assignee.name}, {@code timeline}, etc.) directly from
 * the list response, so that endpoint returns full {@link IncidentResponse}
 * to preserve exact frontend compatibility. This summary type is provided,
 * per this module's requirements, for lighter-weight consumers added later
 * (e.g. a notification payload or a future dashboard widget) that don't need
 * the full detail shape.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "IncidentSummary")
public class IncidentSummaryResponse {

    private String id;
    private String title;
    private String severity;
    private String status;
    private String category;
    private String priority;
    private String assigneeName;
    private int affectedAssetCount;
    private String createdAt;
    private String updatedAt;
    private String dueDate;
}
