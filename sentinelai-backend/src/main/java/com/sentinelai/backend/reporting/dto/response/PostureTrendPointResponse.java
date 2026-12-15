package com.sentinelai.backend.reporting.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One point on the "Security Posture Trend" area chart on
 * {@code ExecutiveReportsPage.tsx}. Built from real historical
 * {@code Report.summary} snapshots (see
 * {@code ReportServiceImpl.getPostureTrend}) - the series is only as long
 * as the number of previously-generated, completed reports; it is not
 * backfilled with fabricated history.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "PostureTrendPoint")
public class PostureTrendPointResponse {

    /** The report's own {@code periodLabel}, e.g. {@code "Q2 2024"}. */
    private String name;

    private double score;
    private double compliance;
}
