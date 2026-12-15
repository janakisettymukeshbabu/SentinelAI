package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "CreateAssessmentRequest")
public class CreateAssessmentRequest {

    @NotBlank(message = "Assessment name is required")
    @Size(max = 200, message = "Name must be at most 200 characters")
    private String name;

    @NotBlank(message = "Framework is required")
    @ValidEnum(enumClass = ComplianceFramework.class, message = "Invalid framework")
    private String framework;

    private String description;

    private String leadAssessor;

    private String leadAssessorUserId;

    private Instant targetDate;
}
