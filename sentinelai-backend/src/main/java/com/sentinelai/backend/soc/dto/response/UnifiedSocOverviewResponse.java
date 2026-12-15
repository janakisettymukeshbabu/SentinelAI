package com.sentinelai.backend.soc.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Unified SOC overview aggregating real metrics across Incidents, Vulnerabilities,
 * Risks, Remediation Tasks, Compliance Gaps, and Security Events.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "UnifiedSocOverview")
public class UnifiedSocOverviewResponse {

    private long activeIncidents;
    private long criticalIncidents;
    private long criticalVulnerabilities;
    private long highRiskItems;
    private long openRemediationTasks;
    private long overdueRemediationTasks;
    private long openComplianceGaps;
    private double eventsPerMinute;
    private long threatsBlocked24h;
    private double mttrMinutes;
    private double slaCompliancePct;
    private List<SocActivityItem> recentActivity;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(name = "SocActivityItem")
    public static class SocActivityItem {
        private String id;
        private String source;
        private String title;
        private String description;
        private String severity;
        private String status;
        private Instant timestamp;
        private String assignee;
    }
}

