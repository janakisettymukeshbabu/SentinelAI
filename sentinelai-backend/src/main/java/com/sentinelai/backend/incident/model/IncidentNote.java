package com.sentinelai.backend.incident.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code IncidentNote} (see {@code src/types/incident.types.ts}). Stored
 * inline within {@code Incident.notes}.
 *
 * <p>{@code Incident.notes} is a non-optional field on the frontend's
 * {@code Incident} interface, so it is kept here (as an empty list by
 * default) purely for response-contract fidelity, even though this module's
 * scope - per the assigned endpoint list - does not include a dedicated
 * "add note" endpoint. {@code authorId} resolves to a full user via
 * {@code UserService}, same as {@code Incident.assigneeId}/{@code reporterId}.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentNote {

    private String id;
    private String content;
    private String authorId;
    private Instant createdAt;
    private boolean isInternal;
}
