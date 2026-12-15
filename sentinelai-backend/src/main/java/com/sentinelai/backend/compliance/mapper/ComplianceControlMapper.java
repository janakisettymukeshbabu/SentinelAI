package com.sentinelai.backend.compliance.mapper;

import com.sentinelai.backend.compliance.dto.request.CreateControlRequest;
import com.sentinelai.backend.compliance.dto.request.EvidenceRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceEvidenceDto;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceEvidence;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Maps between the persisted {@link ComplianceControl} (and its embedded
 * {@link ComplianceEvidence}) and the frontend-facing DTOs, translating enum
 * fields to/from the wire strings the frontend expects. Fully self-contained -
 * {@code uploadedBy}/{@code owner} are plain passthrough strings, same
 * convention as the Vulnerability/Risk modules.
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ComplianceControlMapper {

    // ---------------------------------------------------------------
    // Entity -> DTO
    // ---------------------------------------------------------------

    @Mapping(target = "framework", expression = "java(control.getFramework() == null ? null : control.getFramework().getValue())")
    @Mapping(target = "status", expression = "java(control.getStatus() == null ? null : control.getStatus().getValue())")
    @Mapping(target = "lastAssessed", expression = "java(control.getLastAssessed() == null ? null : control.getLastAssessed().toString())")
    @Mapping(target = "nextReview", expression = "java(control.getNextReview() == null ? null : control.getNextReview().toString())")
    @Mapping(target = "evidence", source = "evidence")
    ComplianceControlResponse toResponse(ComplianceControl control);

    @Mapping(target = "type", expression = "java(evidence.getType() == null ? null : evidence.getType().getValue())")
    @Mapping(target = "status", expression = "java(evidence.getStatus() == null ? null : evidence.getStatus().getValue())")
    @Mapping(target = "uploadedAt", expression = "java(evidence.getUploadedAt() == null ? null : evidence.getUploadedAt().toString())")
    @Mapping(target = "expiresAt", expression = "java(evidence.getExpiresAt() == null ? null : evidence.getExpiresAt().toString())")
    ComplianceEvidenceDto toEvidenceDto(ComplianceEvidence evidence);

    // ---------------------------------------------------------------
    // CreateControlRequest -> new ComplianceControl
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "framework", expression = "java(com.sentinelai.backend.compliance.model.ComplianceFramework.fromValue(request.getFramework()))")
    @Mapping(target = "status", expression = "java(request.getStatus() != null ? com.sentinelai.backend.compliance.model.ControlStatus.fromValue(request.getStatus()) : com.sentinelai.backend.compliance.model.ControlStatus.NOT_IMPLEMENTED)")
    @Mapping(target = "evidence", source = "evidence")
    ComplianceControl toEntity(CreateControlRequest request);

    @Mapping(target = "type", expression = "java(com.sentinelai.backend.compliance.model.EvidenceType.fromValue(request.getType()))")
    @Mapping(target = "status", expression = "java(com.sentinelai.backend.compliance.model.EvidenceStatus.fromValue(request.getStatus()))")
    ComplianceEvidence toEvidenceEntity(EvidenceRequest request);

    // ---------------------------------------------------------------
    // UpdateControlRequest -> existing ComplianceControl (partial update)
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "framework", expression = "java(request.getFramework() != null ? com.sentinelai.backend.compliance.model.ComplianceFramework.fromValue(request.getFramework()) : control.getFramework())")
    @Mapping(target = "status", expression = "java(request.getStatus() != null ? com.sentinelai.backend.compliance.model.ControlStatus.fromValue(request.getStatus()) : control.getStatus())")
    @Mapping(target = "evidence", expression = "java(request.getEvidence() != null ? toEvidenceEntityList(request.getEvidence()) : control.getEvidence())")
    void updateEntityFromRequest(UpdateControlRequest request, @MappingTarget ComplianceControl control);

    java.util.List<ComplianceEvidence> toEvidenceEntityList(java.util.List<EvidenceRequest> requests);
}
