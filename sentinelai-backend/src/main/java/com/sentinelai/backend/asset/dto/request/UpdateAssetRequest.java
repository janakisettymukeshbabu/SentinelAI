package com.sentinelai.backend.asset.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.asset.model.AssetRiskLevel;
import com.sentinelai.backend.asset.model.AssetStatus;
import com.sentinelai.backend.asset.model.AssetType;
import com.sentinelai.backend.asset.model.ComplianceStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Every field is optional - {@code null} means "leave this field unchanged".
 * {@code AssetMapper.updateEntityFromRequest} applies this with
 * {@code NullValuePropertyMappingStrategy.IGNORE}, so a partial body only
 * touches the fields it actually sets.
 */
@Getter
@Setter
@Schema(name = "UpdateAssetRequest")
public class UpdateAssetRequest {

    @Size(max = 200, message = "Name must be at most 200 characters")
    private String name;

    @ValidEnum(enumClass = AssetType.class, caseSensitive = false, message = "Invalid asset type")
    private String type;

    @ValidEnum(enumClass = AssetStatus.class, caseSensitive = false, message = "Invalid asset status")
    private String status;

    private String ipAddress;
    private String macAddress;
    private String hostname;
    private String os;
    private String osVersion;
    private String owner;
    private String department;
    private String location;

    @ValidEnum(enumClass = AssetRiskLevel.class, caseSensitive = false, message = "Invalid criticality")
    private String criticality;

    private List<String> tags;

    @ValidEnum(enumClass = ComplianceStatus.class, caseSensitive = false, message = "Invalid compliance status")
    private String complianceStatus;

    @Min(value = 0, message = "Patch level must be between 0 and 100")
    @Max(value = 100, message = "Patch level must be between 0 and 100")
    private Integer patchLevel;

    @Valid
    private List<SoftwareItemRequest> softwareInventory;

    @Valid
    private List<NetworkPortRequest> networkPorts;

    @Valid
    private List<AssetRelationshipRequest> relationships;
}
