package com.sentinelai.backend.administration.service;

import com.sentinelai.backend.administration.dto.request.ChangeUserRoleRequest;
import com.sentinelai.backend.administration.dto.request.CreateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserStatusRequest;
import com.sentinelai.backend.administration.dto.request.UserFilterRequest;
import com.sentinelai.backend.administration.dto.response.AdminUserResponse;
import com.sentinelai.backend.administration.dto.response.CreateUserResponse;
import com.sentinelai.backend.administration.dto.response.UserManagementStatisticsResponse;
import com.sentinelai.backend.administration.mapper.AdminUserMapper;
import com.sentinelai.backend.administration.repository.AdminUserRepository;
import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.auth.service.RefreshTokenService;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ConflictException;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

/**
 * Default {@link AdminUserService} implementation.
 *
 * <p><strong>No self-registration exists anywhere in this platform</strong> -
 * accounts are admin-provisioned (a standard enterprise B2B convention).
 * {@link #create} and {@link #resetPassword} both generate a random
 * temporary password server-side, encode it via the same {@link PasswordEncoder}
 * bean Auth's {@code SecurityConfig} already registers, and return the raw
 * value exactly once - no email provider exists to deliver it out of band
 * (the same documented constraint as {@code AuthServiceImpl.forgotPassword}).</p>
 *
 * <p>{@link #resetPassword} also revokes every existing refresh token for
 * the user via {@code RefreshTokenService} (Module 1's Auth service) - the
 * same security practice {@code AuthServiceImpl.resetPassword} already
 * applies to self-service resets, reused here rather than reimplemented.</p>
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final String TEMP_PASSWORD_CHARSET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
    private static final int TEMP_PASSWORD_LENGTH = 14;

    private final UserService userService;
    private final AdminUserRepository adminUserRepository;
    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Auditable(action = "USER_CREATED", entityType = "User")
    public CreateUserResponse create(CreateUserRequest request) {
        if (userService.existsByEmail(request.getEmail())) {
            throw new ConflictException("A user with this email already exists");
        }

        UserRole role = UserRole.fromValue(request.getRole());

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setRole(role);
        user.setDepartment(request.getDepartment());
        user.setPermissions(request.getPermissions() != null
                ? parsePermissions(request.getPermissions())
                : RoleDefaults.forRole(role));
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(false);

        if (role == UserRole.ISSUE_SOLVER || role == UserRole.EMPLOYEE) {
            if (request.getPassword() == null || request.getPassword().isBlank()
                    || request.getConfirmPassword() == null || request.getConfirmPassword().isBlank()) {
                throw new BadRequestException("Password and confirm password are required for " + (role == UserRole.EMPLOYEE ? "Employee" : "Issue Solver"));
            }
            if (!request.getPassword().equals(request.getConfirmPassword())) {
                throw new BadRequestException("Passwords do not match");
            }
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user.setProvider(AuthProvider.LOCAL);
        } else {
            // Other administrative roles
            if (request.getPassword() != null && !request.getPassword().isBlank()) {
                if (!request.getPassword().equals(request.getConfirmPassword())) {
                    throw new BadRequestException("Passwords do not match");
                }
                user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            }
            user.setProvider(AuthProvider.LOCAL);
        }

        User saved = userService.save(user);

        return CreateUserResponse.builder()
                .user(adminUserMapper.toResponse(saved))
                .build();
    }

    @Override
    public AdminUserResponse getById(String id) {
        return adminUserMapper.toResponse(userService.findById(id));
    }

    @Override
    public Page<AdminUserResponse> search(UserFilterRequest filter, Pageable pageable) {
        UserRole role = parseRoleOrNull(filter.getRole());
        UserStatus status = parseStatusOrNull(filter.getStatus());
        String department = UserFilterRequest.isBlankOrAll(filter.getDepartment()) ? null : filter.getDepartment();
        String search = UserFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<User> page = adminUserRepository.search(role, status, department, filter.getMfaEnabled(), search, pageable);
        return page.map(adminUserMapper::toResponse);
    }

    @Override
    @Auditable(action = "USER_UPDATED", entityType = "User")
    public AdminUserResponse update(String id, UpdateUserRequest request) {
        User user = userService.findById(id);

        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getDepartment() != null) {
            user.setDepartment(request.getDepartment());
        }
        if (request.getPermissions() != null) {
            user.setPermissions(parsePermissions(request.getPermissions()));
        }

        User saved = userService.save(user);
        return adminUserMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "USER_DELETED", entityType = "User")
    public void delete(String id) {
        User user = userService.findById(id);
        user.setDeleted(true);
        userService.save(user);
    }

    @Override
    @Auditable(action = "USER_STATUS_CHANGED", entityType = "User")
    public AdminUserResponse updateStatus(String id, UpdateUserStatusRequest request) {
        User user = userService.findById(id);
        user.setStatus(UserStatus.fromValue(request.getStatus()));

        User saved = userService.save(user);
        return adminUserMapper.toResponse(saved);
    }

    /**
     * Changing a user's role re-baselines their permissions to that role's
     * defaults ({@link RoleDefaults#forRole}) - any custom permission
     * overrides applied via {@link #update} are intentionally not carried
     * over, since they were granted in the context of the old role.
     */
    @Override
    @Auditable(action = "USER_ROLE_CHANGED", entityType = "User")
    public AdminUserResponse changeRole(String id, ChangeUserRoleRequest request) {
        User user = userService.findById(id);
        UserRole newRole = UserRole.fromValue(request.getRole());

        user.setRole(newRole);
        user.setPermissions(RoleDefaults.forRole(newRole));

        User saved = userService.save(user);
        return adminUserMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "USER_PASSWORD_RESET", entityType = "User")
    public CreateUserResponse resetPassword(String id) {
        User user = userService.findById(id);
        String temporaryPassword = generateTemporaryPassword();

        userService.updatePassword(user, passwordEncoder.encode(temporaryPassword));
        refreshTokenService.revokeAllForUser(user.getId());

        return CreateUserResponse.builder()
                .user(adminUserMapper.toResponse(user))
                .temporaryPassword(temporaryPassword)
                .build();
    }

    @Override
    public UserManagementStatisticsResponse getStats() {
        long total = adminUserRepository.countActive();
        long active = adminUserRepository.countByStatus(UserStatus.ACTIVE);
        long inactive = adminUserRepository.countByStatus(UserStatus.INACTIVE);
        long locked = adminUserRepository.countByStatus(UserStatus.LOCKED);
        long mfaEnabledCount = adminUserRepository.countByMfaEnabled(true);
        long admins = adminUserRepository.countByRole(UserRole.ADMIN) + adminUserRepository.countByRole(UserRole.SUPER_ADMIN);

        double mfaEnabledPercent = total == 0 ? 0.0 : (mfaEnabledCount * 100.0 / total);

        return UserManagementStatisticsResponse.builder()
                .total(total)
                .active(active)
                .inactive(inactive)
                .locked(locked)
                .mfaEnabledPercent(Math.round(mfaEnabledPercent * 10.0) / 10.0)
                .admins(admins)
                .build();
    }

    // --- helpers ---

    private String generateTemporaryPassword() {
        StringBuilder password = new StringBuilder(TEMP_PASSWORD_LENGTH);
        for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
            password.append(TEMP_PASSWORD_CHARSET.charAt(secureRandom.nextInt(TEMP_PASSWORD_CHARSET.length())));
        }
        return password.toString();
    }

    private Set<Permission> parsePermissions(java.util.List<String> values) {
        Set<Permission> permissions = new HashSet<>();
        for (String value : values) {
            try {
                permissions.add(Permission.fromValue(value));
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid permission: " + value);
            }
        }
        return permissions;
    }

    private UserRole parseRoleOrNull(String value) {
        if (UserFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return UserRole.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid role: " + value);
        }
    }

    private UserStatus parseStatusOrNull(String value) {
        if (UserFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return UserStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }
}
