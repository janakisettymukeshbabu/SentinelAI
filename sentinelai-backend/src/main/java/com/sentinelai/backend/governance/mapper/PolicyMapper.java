package com.sentinelai.backend.governance.mapper;

import com.sentinelai.backend.governance.dto.request.CreatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyRequest;
import com.sentinelai.backend.governance.dto.response.PolicyResponse;
import com.sentinelai.backend.governance.model.Policy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Maps between the persisted {@link Policy} and its DTOs.
 *
 * <p>The entity's document-version field is named {@code documentVersion}
 * (not {@code version}) to avoid colliding with {@code BaseEntity.version}
 * (the {@code Long} optimistic-lock field) - see {@code Policy}'s Javadoc.
 * The DTOs keep the field named {@code version} to match the frontend's
 * {@code PolicyRow.version} exactly, so every mapping here is explicit
 * rather than relying on same-name auto-mapping.</p>
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface PolicyMapper {

    @Mapping(target = "version", source = "documentVersion")
    @Mapping(target = "status", expression = "java(policy.getStatus() == null ? null : policy.getStatus().getValue())")
    @Mapping(target = "lastReviewed", expression = "java(policy.getLastReviewed() == null ? null : policy.getLastReviewed().toString())")
    @Mapping(target = "nextReview", expression = "java(policy.getNextReview() == null ? null : policy.getNextReview().toString())")
    @Mapping(target = "linkedFrameworks", expression = "java(policy.getLinkedFrameworks() == null ? null : policy.getLinkedFrameworks().stream().map(com.sentinelai.backend.compliance.model.ComplianceFramework::getValue).toList())")
    PolicyResponse toResponse(Policy policy);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "documentVersion", source = "version")
    Policy toEntity(CreatePolicyRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "documentVersion", source = "version")
    void updateEntityFromRequest(UpdatePolicyRequest request, @MappingTarget Policy policy);
}
