package com.sentinelai.backend.asset.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code Asset} exactly (see {@code src/types/asset.types.ts}).
 * {@code firstDiscovered} is sourced from {@code BaseEntity.createdAt} and
 * {@code updatedAt} from {@code BaseEntity.updatedAt} - see {@code Asset} entity Javadoc.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "Asset")
public class AssetDto {

    private String id;
    private String name;
    private String type;
    private String status;
    private String ipAddress;
    private String macAddress;
    private String hostname;
    private String os;
    private String osVersion;
    private String owner;
    private String department;
    private String location;
    private String criticality;
    private List<String> tags;
    private int vulnerabilities;
    private int openIncidents;
    private String lastSeen;
    private String firstDiscovered;
    private String updatedAt;
    private String complianceStatus;
    private Integer patchLevel;
    private List<SoftwareItemDto> softwareInventory;
    private List<NetworkPortDto> networkPorts;
    private List<AssetRelationshipDto> relationships;
}
