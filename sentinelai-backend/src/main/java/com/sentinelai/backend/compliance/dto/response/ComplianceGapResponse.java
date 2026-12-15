package com.sentinelai.backend.compliance.dto.response;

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
@Schema(name = "ComplianceGap")
public class ComplianceGapResponse {

    private String id;
    private String assessmentId;
    private String controlId;
    private String title;
    private String framework;
    private String severity;
    private String description;
    private String remediation;
    private String owner;
    private String assigneeId;
    private String remediationTaskId;
    private String linkedRiskId;
    private String policyId;
    private String dueDate;
    private String status;
}
