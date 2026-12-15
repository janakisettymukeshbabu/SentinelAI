package com.sentinelai.backend.remediation.dto.response;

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
public class RemediationStatisticsResponse {

    private long total;
    private long assigned;
    private long inProgress;
    private long resolved;
    private long verified;
    private long closed;
    private long overdue;

    private long critical;
    private long high;
    private long medium;
    private long low;

    private long vulnerabilities;
    private long risks;
    private long complianceGaps;
}
