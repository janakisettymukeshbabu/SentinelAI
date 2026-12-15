package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.GapSeverity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Note: {@code status} is not settable here - every new gap starts as {@code OPEN}. */
@Getter
@Setter
@Schema(name = "CreateGapRequest")
public class CreateGapRequest {

    private String assessmentId;

    @NotBlank(message = "Control id is required")
    private String controlId;

    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String assigneeId;

    private String remediationTaskId;

    private String linkedRiskId;

    private String policyId;

    @NotBlank(message = "Framework is required")
    @ValidEnum(enumClass = ComplianceFramework.class, message = "Invalid framework")
    private String framework;

    @NotBlank(message = "Severity is required")
    @ValidEnum(enumClass = GapSeverity.class, caseSensitive = false, message = "Invalid severity")
    private String severity;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Remediation is required")
    private String remediation;

    private String owner;

    private Instant dueDate;
}
