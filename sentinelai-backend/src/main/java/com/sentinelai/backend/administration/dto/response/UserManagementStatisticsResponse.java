package com.sentinelai.backend.administration.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code UserManagementPage.tsx} KPI tiles
 * ({@code total/active/inactive/locked/mfa/admins}) - all real-computed
 * from Module 1's {@code User} collection via {@code AdminUserRepository}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "UserManagementStatistics")
public class UserManagementStatisticsResponse {

    private long total;
    private long active;
    private long inactive;
    private long locked;
    private double mfaEnabledPercent;
    private long admins;
}
