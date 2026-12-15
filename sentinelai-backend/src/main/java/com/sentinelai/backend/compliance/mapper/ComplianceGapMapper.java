package com.sentinelai.backend.compliance.mapper;

import com.sentinelai.backend.compliance.dto.request.CreateGapRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ComplianceGapMapper {

    @Mapping(target = "framework", expression = "java(gap.getFramework() == null ? null : gap.getFramework().getValue())")
    @Mapping(target = "severity", expression = "java(gap.getSeverity() == null ? null : gap.getSeverity().getValue())")
    @Mapping(target = "status", expression = "java(gap.getStatus() == null ? null : gap.getStatus().getValue())")
    @Mapping(target = "dueDate", expression = "java(gap.getDueDate() == null ? null : gap.getDueDate().toString())")
    ComplianceGapResponse toResponse(ComplianceGap gap);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "framework", expression = "java(com.sentinelai.backend.compliance.model.ComplianceFramework.fromValue(request.getFramework()))")
    @Mapping(target = "severity", expression = "java(com.sentinelai.backend.compliance.model.GapSeverity.fromValue(request.getSeverity()))")
    ComplianceGap toEntity(CreateGapRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", expression = "java(request.getStatus() != null ? com.sentinelai.backend.compliance.model.GapStatus.fromValue(request.getStatus()) : gap.getStatus())")
    @Mapping(target = "framework", expression = "java(request.getFramework() != null ? com.sentinelai.backend.compliance.model.ComplianceFramework.fromValue(request.getFramework()) : gap.getFramework())")
    @Mapping(target = "severity", expression = "java(request.getSeverity() != null ? com.sentinelai.backend.compliance.model.GapSeverity.fromValue(request.getSeverity()) : gap.getSeverity())")
    void updateEntityFromRequest(UpdateGapRequest request, @MappingTarget ComplianceGap gap);
}
