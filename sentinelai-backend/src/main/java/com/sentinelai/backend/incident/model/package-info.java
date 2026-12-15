/**
 * The {@code Incident} entity, its embedded documents ({@code TimelineEvent},
 * {@code IncidentEvidence}, {@code IncidentNote}, {@code IncidentMetrics}),
 * and every enum backing their fields - each mirroring the corresponding
 * frontend union type in {@code src/types/incident.types.ts} /
 * {@code common.types.ts} exactly, plus the backend-only
 * {@code IncidentPriority}.
 */
package com.sentinelai.backend.incident.model;
