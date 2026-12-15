package com.sentinelai.backend.administration.mapper;

import com.sentinelai.backend.administration.dto.response.AdminUserResponse;
import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Comparator;
import java.util.List;

/**
 * Maps Module 1's {@link User} entity to {@link AdminUserResponse}. Never
 * touches {@code passwordHash}/{@code mfaSecret} - those fields simply have
 * no target property to map to.
 */
@Mapper(componentModel = "spring")
public interface AdminUserMapper {

    @Mapping(target = "role", expression = "java(user.getRole() == null ? null : user.getRole().getValue())")
    @Mapping(target = "status", expression = "java(user.getStatus() == null ? null : user.getStatus().getValue())")
    @Mapping(target = "lastLogin", expression = "java(user.getLastLogin() == null ? null : user.getLastLogin().toString())")
    @Mapping(target = "createdAt", expression = "java(user.getCreatedAt() == null ? null : user.getCreatedAt().toString())")
    @Mapping(target = "permissions", expression = "java(permissions(user))")
    AdminUserResponse toResponse(User user);

    default List<String> permissions(User user) {
        if (user.getPermissions() == null) {
            return List.of();
        }
        return user.getPermissions().stream()
                .map(Permission::getValue)
                .sorted(Comparator.naturalOrder())
                .toList();
    }
}
