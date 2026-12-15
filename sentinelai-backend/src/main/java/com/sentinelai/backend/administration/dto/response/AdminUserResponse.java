package com.sentinelai.backend.administration.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code UserManagementPage.tsx} {@code UserRow}
 * exactly (id, name, email, role, department, status, mfaEnabled,
 * lastLogin), plus {@code permissions} - meaningful admin data not shown in
 * the table but relevant for a detail view, consistent with how every other
 * module's list/detail responses include full data.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AdminUser")
public class AdminUserResponse {

    private String id;
    private String name;
    private String email;
    private String role;
    private String department;
    private String status;
    private boolean mfaEnabled;
    private String lastLogin;
    private List<String> permissions;
    private String createdAt;
}
