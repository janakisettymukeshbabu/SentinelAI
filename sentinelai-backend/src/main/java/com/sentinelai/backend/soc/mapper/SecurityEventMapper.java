package com.sentinelai.backend.soc.mapper;

import com.sentinelai.backend.soc.dto.request.CreateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.response.SecurityEventResponse;
import com.sentinelai.backend.soc.model.SecurityEvent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Maps between the persisted {@link SecurityEvent} and the response/request
 * DTOs, translating enum fields to/from the lowercase wire strings. Fully
 * self-contained - no external service lookups are needed, since
 * {@code assignedTo} is a plain passthrough string per this module's own
 * convention.
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SecurityEventMapper {

    @Mapping(target = "threatType", expression = "java(event.getThreatType() == null ? null : event.getThreatType().getValue())")
    @Mapping(target = "severity", expression = "java(event.getSeverity() == null ? null : event.getSeverity().getValue())")
    @Mapping(target = "status", expression = "java(event.getStatus() == null ? null : event.getStatus().getValue())")
    @Mapping(target = "detectedAt", expression = "java(event.getCreatedAt() == null ? null : event.getCreatedAt().toString())")
    @Mapping(target = "resolvedAt", expression = "java(event.getResolvedAt() == null ? null : event.getResolvedAt().toString())")
    SecurityEventResponse toResponse(SecurityEvent event);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "resolvedAt", ignore = true)
    @Mapping(target = "threatType", expression = "java(com.sentinelai.backend.soc.model.ThreatType.fromValue(request.getThreatType()))")
    @Mapping(target = "severity", expression = "java(com.sentinelai.backend.soc.model.ThreatSeverity.fromValue(request.getSeverity()))")
    SecurityEvent toEntity(CreateSecurityEventRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "resolvedAt", ignore = true)
    @Mapping(target = "threatType", expression = "java(request.getThreatType() != null ? com.sentinelai.backend.soc.model.ThreatType.fromValue(request.getThreatType()) : event.getThreatType())")
    @Mapping(target = "severity", expression = "java(request.getSeverity() != null ? com.sentinelai.backend.soc.model.ThreatSeverity.fromValue(request.getSeverity()) : event.getSeverity())")
    void updateEntityFromRequest(UpdateSecurityEventRequest request, @MappingTarget SecurityEvent event);
}
