package com.sentinelai.backend.asset.model;

/**
 * Mirrors the frontend's {@code AssetRelationship.relationshipType} union
 * (see {@code src/types/asset.types.ts}):
 * {@code 'depends_on' | 'connected_to' | 'part_of' | 'manages'}.
 */
public enum RelationshipType {

    DEPENDS_ON("depends_on"),
    CONNECTED_TO("connected_to"),
    PART_OF("part_of"),
    MANAGES("manages");

    private final String value;

    RelationshipType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RelationshipType fromValue(String value) {
        for (RelationshipType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown relationship type: " + value);
    }
}
