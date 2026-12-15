package com.sentinelai.backend.administration.controller;

import com.sentinelai.backend.administration.dto.request.ChangeUserRoleRequest;
import com.sentinelai.backend.administration.dto.request.CreateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserStatusRequest;
import com.sentinelai.backend.administration.dto.request.UserFilterRequest;
import com.sentinelai.backend.administration.dto.response.AdminUserResponse;
import com.sentinelai.backend.administration.dto.response.CreateUserResponse;
import com.sentinelai.backend.administration.dto.response.UserManagementStatisticsResponse;
import com.sentinelai.backend.administration.service.AdminUserService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * User Management (Administration) - admin-provisioned account CRUD, status
 * and password management, search/filter/pagination, and statistics over
 * Module 1's {@code User} entity.
 *
 * <p>Baseline permission is the {@code admin} authority (class-level
 * {@code @PreAuthorize}), granted to both {@code ADMIN} and
 * {@code SUPER_ADMIN} roles per Module 1's {@code RoleDefaults} - this
 * covers read/list/search, general update, and status (enable/disable).
 * Four privilege-escalation-sensitive actions are restricted further, via a
 * method-level {@code @PreAuthorize("hasRole('SUPER_ADMIN')")} that
 * overrides the class-level rule for that method only: creating accounts,
 * deleting accounts, changing a user's role, and resetting a password.</p>
 */
@RestController
@RequestMapping("/api/v1/administration/users")
@RequiredArgsConstructor
@Tag(name = "Administration", description = "User account management: provisioning, status/password administration, search/filter, and statistics")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAuthority('admin')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "Search/list users",
            description = "Filter by role, status, department, and MFA enablement, plus free-text search; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<AdminUserResponse>>> search(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean mfaEnabled,
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection) {

        UserFilterRequest filter = new UserFilterRequest();
        filter.setRole(role);
        filter.setStatus(status);
        filter.setDepartment(department);
        filter.setMfaEnabled(mfaEnabled);
        filter.setSearch(search);

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<AdminUserResponse> result = adminUserService.search(filter, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @Operation(summary = "Get user management statistics")
    public ResponseEntity<ApiResponse<UserManagementStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(adminUserService.getStats());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single user by id")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getById(@PathVariable String id) {
        return ApiResponseFactory.ok(adminUserService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Provision a new user account",
            description = "Restricted to SUPER_ADMIN or ADMIN. Generates a random temporary password server-side, returned exactly once - there is no self-registration or email delivery in this platform.")
    public ResponseEntity<ApiResponse<CreateUserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponseFactory.created(adminUserService.create(request), "User created successfully");
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing user",
            description = "Partial update - fields omitted from the body are left unchanged. Email and password are not changed here.")
    public ResponseEntity<ApiResponse<AdminUserResponse>> update(@PathVariable String id, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponseFactory.ok(adminUserService.update(id, request), "User updated successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Delete a user", description = "Restricted to SUPER_ADMIN or ADMIN. Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        adminUserService.delete(id);
        return ApiResponseFactory.noContent("User deleted successfully");
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Transition a user's account status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> updateStatus(@PathVariable String id,
                                                                        @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponseFactory.ok(adminUserService.updateStatus(id, request), "User status updated successfully");
    }

    @PatchMapping("/{id}/enable")
    @Operation(summary = "Enable a user account", description = "Convenience shorthand for PATCH /{id}/status with status=active.")
    public ResponseEntity<ApiResponse<AdminUserResponse>> enable(@PathVariable String id) {
        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus("active");
        return ApiResponseFactory.ok(adminUserService.updateStatus(id, request), "User enabled successfully");
    }

    @PatchMapping("/{id}/disable")
    @Operation(summary = "Disable a user account", description = "Convenience shorthand for PATCH /{id}/status with status=inactive.")
    public ResponseEntity<ApiResponse<AdminUserResponse>> disable(@PathVariable String id) {
        UpdateUserStatusRequest request = new UpdateUserStatusRequest();
        request.setStatus("inactive");
        return ApiResponseFactory.ok(adminUserService.updateStatus(id, request), "User disabled successfully");
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Change a user's role", description = "Restricted to SUPER_ADMIN. Also resets the user's permissions to that role's defaults.")
    public ResponseEntity<ApiResponse<AdminUserResponse>> changeRole(@PathVariable String id,
                                                                      @Valid @RequestBody ChangeUserRoleRequest request) {
        return ApiResponseFactory.ok(adminUserService.changeRole(id, request), "User role updated successfully");
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Administratively reset a user's password",
            description = "Restricted to SUPER_ADMIN. Generates a new random temporary password, returned exactly once, and revokes all of the user's existing refresh tokens.")
    public ResponseEntity<ApiResponse<CreateUserResponse>> resetPassword(@PathVariable String id) {
        return ApiResponseFactory.ok(adminUserService.resetPassword(id), "Password reset successfully");
    }
}
