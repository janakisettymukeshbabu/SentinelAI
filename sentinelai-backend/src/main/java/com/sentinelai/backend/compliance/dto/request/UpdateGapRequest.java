package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.GapSeverity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "UpdateGapRequest")
public class UpdateGapRequest {

    private String assessmentId;

    private String controlId;

    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String assigneeId;

    private String remediationTaskId;

    private String linkedRiskId;

    private String policyId;

    @ValidEnum(enumClass = com.sentinelai.backend.compliance.model.GapStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;

    @ValidEnum(enumClass = ComplianceFramework.class, message = "Invalid framework")
    private String framework;

    @ValidEnum(enumClass = GapSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    private String description;

    private String remediation;

    private String owner;

    private Instant dueDate;
}
