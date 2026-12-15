package com.sentinelai.backend.incident.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code IncidentEvidence} exactly (see {@code src/types/incident.types.ts}).
 * Stored inline within {@code Incident.evidence}.
 *
 * <p>No dedicated "upload evidence" endpoint exists in this module's scope
 * (that belongs with a future file-storage integration) - the list is
 * populated as empty on creation and available for a later module to append to.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentEvidence {

    private String id;
    private String name;
    private EvidenceType type;
    private long size;
    private String uploadedBy;
    private Instant uploadedAt;
    private String hash;
    private String url;
}
