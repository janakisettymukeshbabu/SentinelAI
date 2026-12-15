package com.sentinelai.backend.asset.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code AssetRelationship} exactly (see {@code src/types/asset.types.ts}).
 * Stored inline within {@code Asset.relationships}.
 *
 * <p>{@code relatedAssetId}/{@code relatedAssetName} are denormalized
 * (duplicated from the related {@code Asset} at the time the relationship is
 * recorded) rather than a live lookup, matching the frontend's own shape -
 * it expects the name inline, not a second fetch.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetRelationship {

    private String relatedAssetId;
    private String relatedAssetName;
    private RelationshipType relationshipType;
}
