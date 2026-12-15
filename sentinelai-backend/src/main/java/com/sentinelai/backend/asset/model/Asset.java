package com.sentinelai.backend.asset.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The persisted asset record. Mirrors the frontend's {@code Asset} (see
 * {@code src/types/asset.types.ts}), with two deliberate reuses of
 * {@link BaseEntity} rather than duplicate fields:
 * <ul>
 *   <li>{@code Asset.firstDiscovered} maps to {@link BaseEntity#getCreatedAt()} -
 *       "first discovered" and "record created" are the same moment for this entity.</li>
 *   <li>{@code Asset.updatedAt} maps directly to {@link BaseEntity#getUpdatedAt()}.</li>
 * </ul>
 * {@link #lastSeen} is intentionally separate from {@code updatedAt}: it
 * represents the most recent detection/heartbeat (e.g. from a future
 * discovery-scan integration), whereas {@code updatedAt} reflects any field
 * edit at all.
 */
@Document(collection = "assets")
@Getter
@Setter
public class Asset extends BaseEntity {

    @Indexed
    private String name;

    @Indexed
    private AssetType type;

    @Indexed
    private AssetStatus status = AssetStatus.ACTIVE;

    private String ipAddress;
    private String macAddress;
    private String hostname;
    private String os;
    private String osVersion;
    private String owner;
    private String department;
    private String location;

    @Indexed
    private AssetRiskLevel criticality;

    private List<String> tags = new ArrayList<>();

    private int vulnerabilities = 0;
    private int openIncidents = 0;

    private Instant lastSeen;

    private ComplianceStatus complianceStatus;

    /** Percentage, 0-100. */
    private Integer patchLevel;

    private List<SoftwareItem> softwareInventory = new ArrayList<>();
    private List<NetworkPort> networkPorts = new ArrayList<>();
    private List<AssetRelationship> relationships = new ArrayList<>();
}
