package com.sentinelai.backend.governance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code PolicyManagementPage.tsx} KPI tiles
 * ({@code total}, {@code active}, {@code review}, {@code draft},
 * {@code overdue}) - all real-computed from persisted {@code Policy}
 * records.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "PolicyStatistics")
public class PolicyStatisticsResponse {

    private long total;
    private long active;
    private long review;
    private long draft;
    private long overdue;
}
