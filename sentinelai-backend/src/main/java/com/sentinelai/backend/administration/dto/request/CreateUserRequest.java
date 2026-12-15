package com.sentinelai.backend.administration.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.user.model.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Admin-provisioned account creation - there is no self-registration
 * endpoint anywhere in this platform (accounts are admin-provisioned, an
 * enterprise B2B convention). A random temporary password is generated
 * server-side and returned exactly once in {@code CreateUserResponse} - see
 * {@code AdminUserServiceImpl.create} - since no email provider exists to
 * deliver it out of band (same documented constraint as Auth module's
 * forgot-password flow).
 *
 * <p>{@code permissions} is optional - {@code RoleDefaults.forRole(role)}
 * (Module 1) is used when omitted.</p>
 */
@Getter
@Setter
@Schema(name = "CreateUserRequest")
public class CreateUserRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Role is required")
    @ValidEnum(enumClass = UserRole.class, caseSensitive = false, message = "Invalid role")
    private String role;

    /** Required only for ISSUE_SOLVER. Not required for EMPLOYEE (Google Sign-In). */
    private String password;

    private String confirmPassword;

    private String department;

    /** Optional - defaults to the role's standard permission set (Module 1's RoleDefaults) when omitted. */
    private List<String> permissions;
}
