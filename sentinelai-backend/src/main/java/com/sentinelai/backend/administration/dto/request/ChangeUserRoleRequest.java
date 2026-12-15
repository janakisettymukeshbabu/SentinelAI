package com.sentinelai.backend.administration.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.user.model.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Body for {@code PATCH /{id}/role}. Deliberately a separate endpoint/DTO
 * from {@link UpdateUserRequest} (which no longer accepts a {@code role}
 * field) - role changes are a privilege-escalation-sensitive action
 * restricted to {@code SUPER_ADMIN} only, and keeping it off the general
 * update path means there's no way to change a user's role through a
 * lower-privileged call.
 */
@Getter
@Setter
@Schema(name = "ChangeUserRoleRequest")
public class ChangeUserRoleRequest {

    @NotBlank(message = "Role is required")
    @ValidEnum(enumClass = UserRole.class, caseSensitive = false, message = "Invalid role")
    private String role;
}
