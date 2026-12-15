package com.sentinelai.backend.asset.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AssetRelationship")
public class AssetRelationshipDto {

    private String relatedAssetId;
    private String relatedAssetName;
    private String relationshipType;
}
