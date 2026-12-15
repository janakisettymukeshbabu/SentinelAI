package com.sentinelai.backend.administration.service;

import com.sentinelai.backend.administration.dto.request.ChangeUserRoleRequest;
import com.sentinelai.backend.administration.dto.request.CreateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserRequest;
import com.sentinelai.backend.administration.dto.request.UpdateUserStatusRequest;
import com.sentinelai.backend.administration.dto.request.UserFilterRequest;
import com.sentinelai.backend.administration.dto.response.AdminUserResponse;
import com.sentinelai.backend.administration.dto.response.CreateUserResponse;
import com.sentinelai.backend.administration.dto.response.UserManagementStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminUserService {

    CreateUserResponse create(CreateUserRequest request);

    AdminUserResponse getById(String id);

    Page<AdminUserResponse> search(UserFilterRequest filter, Pageable pageable);

    AdminUserResponse update(String id, UpdateUserRequest request);

    void delete(String id);

    AdminUserResponse updateStatus(String id, UpdateUserStatusRequest request);

    AdminUserResponse changeRole(String id, ChangeUserRoleRequest request);

    CreateUserResponse resetPassword(String id);

    UserManagementStatisticsResponse getStats();
}
