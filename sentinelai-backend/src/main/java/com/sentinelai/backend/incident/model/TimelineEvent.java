package com.sentinelai.backend.incident.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code TimelineEvent} exactly (see {@code src/types/common.types.ts}).
 * Stored inline within {@code Incident.timeline}.
 *
 * <p>Entries are appended automatically by {@code IncidentServiceImpl} on
 * creation, status transitions, and assignment - there is no dedicated
 * "add timeline event" endpoint in this module's scope.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimelineEvent {

    private String id;
    private Instant timestamp;
    private String title;
    private String description;
    private TimelineEventType type;
    private String user;
}
