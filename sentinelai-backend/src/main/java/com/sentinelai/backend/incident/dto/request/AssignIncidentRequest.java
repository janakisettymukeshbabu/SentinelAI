package com.sentinelai.backend.incident.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * {@code assigneeId == null} unassigns the incident;
 * {@code assigneeId} otherwise must reference a real user (validated via
 * {@code UserService.findById} in {@code IncidentServiceImpl}, which throws
 * {@code ResourceNotFoundException} for an unknown id).
 */
@Getter
@Setter
@Schema(name = "AssignIncidentRequest")
public class AssignIncidentRequest {

    private String assigneeId;
}
