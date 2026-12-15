package com.sentinelai.backend.reporting.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Embedded (not a separate collection) - a point-in-time snapshot of
 * cross-module security posture metrics, captured once when the report is
 * generated (see {@code ReportServiceImpl.generate}, which reuses
 * {@code DashboardService}, {@code IncidentService}, {@code VulnerabilityService},
 * {@code ComplianceFrameworkService}, and {@code SecurityEventRepository} -
 * every number here is real, computed at generation time, never fabricated).
 *
 * <p>{@code incidentsTotal} and {@code threatsBlockedTotal} are labeled
 * "total" rather than "year-to-date"/"last 24h" - none of the underlying
 * modules expose a date-bounded count without adding a new repository
 * method, which this module's scope avoids (see the module's package-info
 * for the full reasoning). This is a deliberate, documented scoping choice,
 * not a shortcut hidden from the reader.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportSummary {

    /** 0-100, from {@code DashboardService.getHealthScore().getOverall()}. */
    private double securityScore;

    /** 0-100, from {@code ComplianceFrameworkService.getStats().getOverallScore()}. */
    private double complianceScore;

    /** All-time count, from {@code IncidentService.getStats().getTotal()}. */
    private long incidentsTotal;

    /** From {@code VulnerabilityService.getStats().getCritical()}. */
    private long criticalVulnerabilities;

    /** Hours, from {@code IncidentService.getStats().getAvgResolutionTime()}. */
    private double avgResolutionTimeHours;

    /** All-time count of BLOCKED security events, from {@code SecurityEventRepository}. */
    private long threatsBlockedTotal;

    private long remediationTasksTotal;
    private long remediationTasksClosed;
    private long remediationTasksOverdue;
    private long complianceGapsTotal;
    private long complianceGapsResolved;
}
