/**
 * {@code IncidentMapper} (MapStruct): entity<->DTO conversions including
 * enum-to-lowercase-wire-string translation, request->entity creation,
 * null-ignoring partial-update mapping, and user-reference resolution
 * threaded through via MapStruct's {@code @Context} mechanism rather than
 * the mapper depending on any service directly.
 */
package com.sentinelai.backend.incident.mapper;
