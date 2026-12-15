package com.sentinelai.backend.incident.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code IncidentMetrics} exactly (see {@code src/types/incident.types.ts}).
 * Stored inline as {@code Incident.metrics}. All fields are optional/nullable,
 * matching the frontend (an incident with no activity yet has {@code {}}).
 *
 * <p>{@code mttr} (minutes) is computed automatically by
 * {@code IncidentServiceImpl} when an incident transitions to
 * {@code RESOLVED} - see {@code updateStatus}. The other fields
 * (mttd/mtta/responseTime/containmentTime) require signals this module does
 * not yet have (e.g. detection-system timestamps) and are left for a future
 * module/integration to populate; they are not silently faked.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentMetrics {

    private Double mttr;
    private Double mttd;
    private Double mtta;
    private Double responseTime;
    private Double containmentTime;
}
