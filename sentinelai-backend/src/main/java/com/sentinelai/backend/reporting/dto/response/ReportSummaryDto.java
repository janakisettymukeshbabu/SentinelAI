package com.sentinelai.backend.reporting.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ReportSummary")
public class ReportSummaryDto {

    private double securityScore;
    private double complianceScore;
    private long incidentsTotal;
    private long criticalVulnerabilities;
    private double avgResolutionTimeHours;
    private long threatsBlockedTotal;
    private long remediationTasksTotal;
    private long remediationTasksClosed;
    private long remediationTasksOverdue;
    private long complianceGapsTotal;
    private long complianceGapsResolved;
}
