package com.sentinelai.backend.incident.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code User} exactly (see {@code src/types/common.types.ts}),
 * used to embed {@code Incident.assignee}/{@code reporter}/{@code IncidentNote.author}
 * as full user objects, matching the frontend contract precisely.
 *
 * <p>Deliberately scoped to this module rather than added to the {@code user}
 * or {@code auth} packages (Modules 1/2 must not be touched) - it is built
 * from {@code User} (Module 1's entity) via {@code IncidentMapper}, using
 * only the read-only {@code UserService.findById} already exposed by that
 * module.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "IncidentUser")
public class IncidentUserDto {

    private String id;
    private String name;
    private String email;
    private String role;
    private String avatar;
    private String department;
    private String lastLogin;
    private String status;
    private boolean mfaEnabled;
    private String createdAt;
    private String updatedAt;
}
