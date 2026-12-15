package com.sentinelai.backend.asset.mapper;

import com.sentinelai.backend.asset.dto.request.AssetRelationshipRequest;
import com.sentinelai.backend.asset.dto.request.CreateAssetRequest;
import com.sentinelai.backend.asset.dto.request.NetworkPortRequest;
import com.sentinelai.backend.asset.dto.request.SoftwareItemRequest;
import com.sentinelai.backend.asset.dto.request.UpdateAssetRequest;
import com.sentinelai.backend.asset.dto.response.AssetDto;
import com.sentinelai.backend.asset.dto.response.AssetRelationshipDto;
import com.sentinelai.backend.asset.dto.response.NetworkPortDto;
import com.sentinelai.backend.asset.dto.response.SoftwareItemDto;
import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.model.AssetRelationship;
import com.sentinelai.backend.asset.model.NetworkPort;
import com.sentinelai.backend.asset.model.SoftwareItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Maps between the persisted {@link Asset} (and its embedded documents) and
 * the frontend-facing DTOs, translating enum fields to/from the lowercase
 * wire strings the frontend expects.
 *
 * <p>{@link #updateEntityFromRequest} implements partial-update semantics:
 * with {@code nullValuePropertyMappingStrategy = IGNORE}, a {@code null}
 * field on {@link UpdateAssetRequest} leaves the corresponding entity field
 * untouched for ordinary same-type properties. The four enum-typed fields
 * (type/status/criticality/complianceStatus) need an explicit null-fallback
 * expression instead, since converting String→enum is a custom expression
 * that bypasses the IGNORE strategy - see the inline comments below.</p>
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface AssetMapper {

    // ---------------------------------------------------------------
    // Entity -> DTO
    // ---------------------------------------------------------------

    @Mapping(target = "type", expression = "java(asset.getType() == null ? null : asset.getType().getValue())")
    @Mapping(target = "status", expression = "java(asset.getStatus() == null ? null : asset.getStatus().getValue())")
    @Mapping(target = "criticality", expression = "java(asset.getCriticality() == null ? null : asset.getCriticality().getValue())")
    @Mapping(target = "complianceStatus", expression = "java(asset.getComplianceStatus() == null ? null : asset.getComplianceStatus().getValue())")
    @Mapping(target = "lastSeen", expression = "java(asset.getLastSeen() == null ? null : asset.getLastSeen().toString())")
    @Mapping(target = "firstDiscovered", expression = "java(asset.getCreatedAt() == null ? null : asset.getCreatedAt().toString())")
    @Mapping(target = "updatedAt", expression = "java(asset.getUpdatedAt() == null ? null : asset.getUpdatedAt().toString())")
    @Mapping(target = "softwareInventory", source = "softwareInventory")
    @Mapping(target = "networkPorts", source = "networkPorts")
    @Mapping(target = "relationships", source = "relationships")
    AssetDto toDto(Asset asset);

    @Mapping(target = "licenseStatus", expression = "java(item.getLicenseStatus() == null ? null : item.getLicenseStatus().getValue())")
    @Mapping(target = "installedAt", expression = "java(item.getInstalledAt() == null ? null : item.getInstalledAt().toString())")
    SoftwareItemDto toDto(SoftwareItem item);

    @Mapping(target = "protocol", expression = "java(port.getProtocol() == null ? null : port.getProtocol().getValue())")
    @Mapping(target = "state", expression = "java(port.getState() == null ? null : port.getState().getValue())")
    NetworkPortDto toDto(NetworkPort port);

    @Mapping(target = "relationshipType", expression = "java(relationship.getRelationshipType() == null ? null : relationship.getRelationshipType().getValue())")
    AssetRelationshipDto toDto(AssetRelationship relationship);

    // ---------------------------------------------------------------
    // CreateAssetRequest -> new Asset
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "vulnerabilities", ignore = true)
    @Mapping(target = "openIncidents", ignore = true)
    @Mapping(target = "lastSeen", ignore = true) // set explicitly by AssetServiceImpl on create
    @Mapping(target = "type", expression = "java(com.sentinelai.backend.asset.model.AssetType.fromValue(request.getType()))")
    @Mapping(target = "status", expression = "java(request.getStatus() != null ? com.sentinelai.backend.asset.model.AssetStatus.fromValue(request.getStatus()) : com.sentinelai.backend.asset.model.AssetStatus.ACTIVE)")
    @Mapping(target = "criticality", expression = "java(com.sentinelai.backend.asset.model.AssetRiskLevel.fromValue(request.getCriticality()))")
    @Mapping(target = "complianceStatus", expression = "java(request.getComplianceStatus() != null ? com.sentinelai.backend.asset.model.ComplianceStatus.fromValue(request.getComplianceStatus()) : null)")
    @Mapping(target = "softwareInventory", source = "softwareInventory")
    @Mapping(target = "networkPorts", source = "networkPorts")
    @Mapping(target = "relationships", source = "relationships")
    Asset toEntity(CreateAssetRequest request);

    @Mapping(target = "licenseStatus", expression = "java(com.sentinelai.backend.asset.model.LicenseStatus.fromValue(request.getLicenseStatus()))")
    SoftwareItem toEntity(SoftwareItemRequest request);

    @Mapping(target = "protocol", expression = "java(com.sentinelai.backend.asset.model.NetworkProtocol.fromValue(request.getProtocol()))")
    @Mapping(target = "state", expression = "java(com.sentinelai.backend.asset.model.PortState.fromValue(request.getState()))")
    NetworkPort toEntity(NetworkPortRequest request);

    @Mapping(target = "relationshipType", expression = "java(com.sentinelai.backend.asset.model.RelationshipType.fromValue(request.getRelationshipType()))")
    AssetRelationship toEntity(AssetRelationshipRequest request);

    // ---------------------------------------------------------------
    // UpdateAssetRequest -> existing Asset (partial update)
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "vulnerabilities", ignore = true)
    @Mapping(target = "openIncidents", ignore = true)
    @Mapping(target = "lastSeen", ignore = true)
    @Mapping(target = "type", expression = "java(request.getType() != null ? com.sentinelai.backend.asset.model.AssetType.fromValue(request.getType()) : asset.getType())")
    @Mapping(target = "status", expression = "java(request.getStatus() != null ? com.sentinelai.backend.asset.model.AssetStatus.fromValue(request.getStatus()) : asset.getStatus())")
    @Mapping(target = "criticality", expression = "java(request.getCriticality() != null ? com.sentinelai.backend.asset.model.AssetRiskLevel.fromValue(request.getCriticality()) : asset.getCriticality())")
    @Mapping(target = "complianceStatus", expression = "java(request.getComplianceStatus() != null ? com.sentinelai.backend.asset.model.ComplianceStatus.fromValue(request.getComplianceStatus()) : asset.getComplianceStatus())")
    @Mapping(target = "softwareInventory", source = "softwareInventory")
    @Mapping(target = "networkPorts", source = "networkPorts")
    @Mapping(target = "relationships", source = "relationships")
    void updateEntityFromRequest(UpdateAssetRequest request, @MappingTarget Asset asset);
}
