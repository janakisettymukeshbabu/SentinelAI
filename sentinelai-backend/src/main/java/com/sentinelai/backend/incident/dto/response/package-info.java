/**
 * Outbound response bodies for the Incident module. {@code IncidentResponse}
 * mirrors the frontend's {@code Incident} exactly; {@code IncidentUserDto}
 * mirrors {@code common.types.ts}'s {@code User} (scoped to this module so
 * Modules 1/2 need no changes); {@code IncidentSummaryResponse} is a lighter
 * projection for future non-list-page consumers (see its own Javadoc for why
 * it is not the list endpoint's return type).
 */
package com.sentinelai.backend.incident.dto.response;
