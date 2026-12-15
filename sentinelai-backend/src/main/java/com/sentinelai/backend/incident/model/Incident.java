package com.sentinelai.backend.incident.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The persisted incident record. Mirrors the frontend's {@code Incident}
 * (see {@code src/types/incident.types.ts}), with {@code createdAt}/
 * {@code updatedAt} reused directly from {@link BaseEntity} rather than
 * duplicated.
 *
 * <p>{@code assigneeId}/{@code reporterId} store only the referenced user's
 * id - {@code IncidentMapper}/{@code IncidentServiceImpl} resolve the full
 * user via {@code UserService} (Module 1) when building the response DTO,
 * exactly mirroring how the frontend's {@code Incident.assignee}/
 * {@code reporter} are full {@code User} objects. Similarly,
 * {@code affectedAssets} stores {@code Asset} ids/names as plain strings
 * (matching the frontend's {@code string[]} shape exactly) with no live
 * join back to the Asset module - this module only references those ids,
 * it never queries or depends on {@code AssetRepository}.</p>
 *
 * <p>Indexes: {@code status}, {@code severity}, and {@code assigneeId} are
 * field-level {@code @Indexed}; {@code createdAt} is indexed via
 * {@code @CompoundIndex} since it's inherited from {@link BaseEntity} (which
 * this module must not modify) rather than declared on this class. A
 * compound (status, severity) index is added as well, since filtering by
 * both together is the primary incident-queue query pattern.</p>
 */
@Document(collection = "incidents")
@CompoundIndexes({
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}"),
        @CompoundIndex(name = "status_severity_idx", def = "{'status': 1, 'severity': 1}")
})
@Getter
@Setter
public class Incident extends BaseEntity {

    private String title;

    private String description;

    @Indexed
    private IncidentSeverity severity;

    @Indexed
    private IncidentStatus status = IncidentStatus.OPEN;

    private IncidentCategory category;

    private IncidentPriority priority;

    @Indexed
    private String assigneeId;

    private String reporterId;

    private List<String> affectedAssets = new ArrayList<>();
    private List<String> affectedSystems = new ArrayList<>();
    private List<String> tags = new ArrayList<>();

    private Instant resolvedAt;
    private Instant closedAt;
    private Instant dueDate;

    private List<TimelineEvent> timeline = new ArrayList<>();
    private List<IncidentEvidence> evidence = new ArrayList<>();
    private List<IncidentNote> notes = new ArrayList<>();

    private IncidentMetrics metrics = IncidentMetrics.builder().build();

    private List<String> iocIndicators = new ArrayList<>();
    private List<String> mitreTechniques = new ArrayList<>();
}
