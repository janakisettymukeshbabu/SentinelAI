package com.sentinelai.backend.asset.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.asset.model.RelationshipType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(name = "AssetRelationshipRequest")
public class AssetRelationshipRequest {

    @NotBlank(message = "Related asset id is required")
    private String relatedAssetId;

    @NotBlank(message = "Related asset name is required")
    private String relatedAssetName;

    @NotBlank(message = "Relationship type is required")
    @ValidEnum(enumClass = RelationshipType.class, caseSensitive = false, message = "Invalid relationship type")
    private String relationshipType;
}
