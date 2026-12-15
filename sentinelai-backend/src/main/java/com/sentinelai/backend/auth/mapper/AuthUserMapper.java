package com.sentinelai.backend.auth.mapper;

import com.sentinelai.backend.auth.dto.response.AuthUserDto;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Maps the persisted {@link User} to the frontend-facing {@link AuthUserDto}.
 * Handles the enum→lowercase-wire-string conversion so the entity can use
 * proper Java enums internally while the API surface matches
 * {@code AuthUser} exactly.
 */
@Mapper(componentModel = "spring")
public interface AuthUserMapper {

    @Mapping(target = "role", expression = "java(role(user))")
    @Mapping(target = "status", expression = "java(status(user))")
    @Mapping(target = "permissions", expression = "java(permissions(user))")
    @Mapping(target = "lastLogin", expression = "java(instantToString(user.getLastLogin()))")
    AuthUserDto toAuthUserDto(User user);

    default String status(User user) {
        com.sentinelai.backend.user.model.UserStatus status = user.getStatus();
        return status == null ? "active" : status.getValue();
    }

    default String role(User user) {
        UserRole role = user.getRole();
        return role == null ? null : role.getValue();
    }

    default List<String> permissions(User user) {
        Set<Permission> permissions = user.getPermissions();
        if (permissions == null) {
            return List.of();
        }
        return permissions.stream()
                .map(Permission::getValue)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    default String instantToString(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
