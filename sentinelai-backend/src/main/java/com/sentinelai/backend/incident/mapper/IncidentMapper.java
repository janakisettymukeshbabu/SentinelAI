package com.sentinelai.backend.incident.mapper;

import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentRequest;
import com.sentinelai.backend.incident.dto.response.IncidentEvidenceDto;
import com.sentinelai.backend.incident.dto.response.IncidentMetricsDto;
import com.sentinelai.backend.incident.dto.response.IncidentNoteDto;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.dto.response.IncidentSummaryResponse;
import com.sentinelai.backend.incident.dto.response.IncidentUserDto;
import com.sentinelai.backend.incident.dto.response.TimelineEventDto;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentEvidence;
import com.sentinelai.backend.incident.model.IncidentNote;
import com.sentinelai.backend.incident.model.IncidentMetrics;
import com.sentinelai.backend.incident.model.TimelineEvent;
import com.sentinelai.backend.user.model.User;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.Map;

/**
 * Maps between the persisted {@link Incident} (and its embedded documents)
 * and the frontend-facing DTOs.
 *
 * <p>This mapper is deliberately kept pure/stateless (no injected
 * dependencies) - {@code IncidentServiceImpl} resolves
 * {@code assignee}/{@code reporter} via {@code UserService} (Module 1) and
 * passes the already-built {@link IncidentUserDto}s in as method parameters,
 * and note authors are threaded through nested list mapping via MapStruct's
 * {@code @Context} mechanism ({@code usersById}) rather than the mapper
 * calling out to a service itself. This keeps entity<->DTO translation
 * logic and user-lookup I/O cleanly separated.</p>
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface IncidentMapper {

    // ---------------------------------------------------------------
    // Entity -> DTO (full detail)
    // ---------------------------------------------------------------

    @Mapping(target = "id", source = "incident.id")
    @Mapping(target = "severity", expression = "java(incident.getSeverity() == null ? null : incident.getSeverity().getValue())")
    @Mapping(target = "status", expression = "java(incident.getStatus() == null ? null : incident.getStatus().getValue())")
    @Mapping(target = "category", expression = "java(incident.getCategory() == null ? null : incident.getCategory().getValue())")
    @Mapping(target = "priority", expression = "java(incident.getPriority() == null ? null : incident.getPriority().getValue())")
    @Mapping(target = "reporterId", source = "incident.reporterId")
    @Mapping(target = "assigneeId", source = "incident.assigneeId")
    @Mapping(target = "assignee", source = "assignee")
    @Mapping(target = "reporter", source = "reporter")
    @Mapping(target = "createdAt", expression = "java(incident.getCreatedAt() == null ? null : incident.getCreatedAt().toString())")
    @Mapping(target = "updatedAt", expression = "java(incident.getUpdatedAt() == null ? null : incident.getUpdatedAt().toString())")
    @Mapping(target = "resolvedAt", expression = "java(incident.getResolvedAt() == null ? null : incident.getResolvedAt().toString())")
    @Mapping(target = "closedAt", expression = "java(incident.getClosedAt() == null ? null : incident.getClosedAt().toString())")
    @Mapping(target = "dueDate", expression = "java(incident.getDueDate() == null ? null : incident.getDueDate().toString())")
    @Mapping(target = "timeline", source = "incident.timeline")
    @Mapping(target = "evidence", source = "incident.evidence")
    @Mapping(target = "notes", source = "incident.notes")
    @Mapping(target = "metrics", source = "incident.metrics")
    IncidentResponse toResponse(Incident incident, IncidentUserDto assignee, IncidentUserDto reporter,
                                @Context Map<String, IncidentUserDto> usersById);

    @Mapping(target = "type", expression = "java(event.getType() == null ? null : event.getType().getValue())")
    @Mapping(target = "timestamp", expression = "java(event.getTimestamp() == null ? null : event.getTimestamp().toString())")
    TimelineEventDto toTimelineDto(TimelineEvent event);

    @Mapping(target = "type", expression = "java(evidence.getType() == null ? null : evidence.getType().getValue())")
    @Mapping(target = "uploadedAt", expression = "java(evidence.getUploadedAt() == null ? null : evidence.getUploadedAt().toString())")
    IncidentEvidenceDto toEvidenceDto(IncidentEvidence evidence);

    @Mapping(target = "author", expression = "java(usersById.get(note.getAuthorId()))")
    @Mapping(target = "createdAt", expression = "java(note.getCreatedAt() == null ? null : note.getCreatedAt().toString())")
    @Mapping(target = "isInternal", expression = "java(note.isInternal())")
    IncidentNoteDto toNoteDto(IncidentNote note, @Context Map<String, IncidentUserDto> usersById);

    IncidentMetricsDto toMetricsDto(IncidentMetrics metrics);

    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getValue())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getValue())")
    @Mapping(target = "lastLogin", expression = "java(user.getLastLogin() == null ? null : user.getLastLogin().toString())")
    @Mapping(target = "createdAt", expression = "java(user.getCreatedAt() == null ? null : user.getCreatedAt().toString())")
    @Mapping(target = "updatedAt", expression = "java(user.getUpdatedAt() == null ? null : user.getUpdatedAt().toString())")
    IncidentUserDto toUserDto(User user);

    // ---------------------------------------------------------------
    // Entity -> DTO (summary projection)
    // ---------------------------------------------------------------

    @Mapping(target = "severity", expression = "java(incident.getSeverity() == null ? null : incident.getSeverity().getValue())")
    @Mapping(target = "status", expression = "java(incident.getStatus() == null ? null : incident.getStatus().getValue())")
    @Mapping(target = "category", expression = "java(incident.getCategory() == null ? null : incident.getCategory().getValue())")
    @Mapping(target = "priority", expression = "java(incident.getPriority() == null ? null : incident.getPriority().getValue())")
    @Mapping(target = "assigneeName", source = "assigneeName")
    @Mapping(target = "affectedAssetCount", expression = "java(incident.getAffectedAssets() == null ? 0 : incident.getAffectedAssets().size())")
    @Mapping(target = "createdAt", expression = "java(incident.getCreatedAt() == null ? null : incident.getCreatedAt().toString())")
    @Mapping(target = "updatedAt", expression = "java(incident.getUpdatedAt() == null ? null : incident.getUpdatedAt().toString())")
    @Mapping(target = "dueDate", expression = "java(incident.getDueDate() == null ? null : incident.getDueDate().toString())")
    IncidentSummaryResponse toSummary(Incident incident, String assigneeName);

    // ---------------------------------------------------------------
    // CreateIncidentRequest -> new Incident
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "assigneeId", ignore = true)
    @Mapping(target = "reporterId", ignore = true)
    @Mapping(target = "resolvedAt", ignore = true)
    @Mapping(target = "closedAt", ignore = true)
    @Mapping(target = "timeline", ignore = true)
    @Mapping(target = "evidence", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "metrics", ignore = true)
    @Mapping(target = "severity", expression = "java(com.sentinelai.backend.incident.model.IncidentSeverity.fromValue(request.getSeverity()))")
    @Mapping(target = "category", expression = "java(com.sentinelai.backend.incident.model.IncidentCategory.fromValue(request.getCategory()))")
    @Mapping(target = "priority", expression = "java(request.getPriority() != null ? com.sentinelai.backend.incident.model.IncidentPriority.fromValue(request.getPriority()) : null)")
    Incident toEntity(CreateIncidentRequest request);

    // ---------------------------------------------------------------
    // UpdateIncidentRequest -> existing Incident (partial update)
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "assigneeId", ignore = true)
    @Mapping(target = "reporterId", ignore = true)
    @Mapping(target = "resolvedAt", ignore = true)
    @Mapping(target = "closedAt", ignore = true)
    @Mapping(target = "timeline", ignore = true)
    @Mapping(target = "evidence", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "metrics", ignore = true)
    @Mapping(target = "severity", expression = "java(request.getSeverity() != null ? com.sentinelai.backend.incident.model.IncidentSeverity.fromValue(request.getSeverity()) : incident.getSeverity())")
    @Mapping(target = "category", expression = "java(request.getCategory() != null ? com.sentinelai.backend.incident.model.IncidentCategory.fromValue(request.getCategory()) : incident.getCategory())")
    @Mapping(target = "priority", expression = "java(request.getPriority() != null ? com.sentinelai.backend.incident.model.IncidentPriority.fromValue(request.getPriority()) : incident.getPriority())")
    void updateEntityFromRequest(UpdateIncidentRequest request, @MappingTarget Incident incident);
}
