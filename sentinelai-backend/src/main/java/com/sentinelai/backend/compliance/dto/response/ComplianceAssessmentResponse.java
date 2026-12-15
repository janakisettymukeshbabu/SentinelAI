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
@Schema(name = "ComplianceAssessmentResponse")
public class ComplianceAssessmentResponse {

    private String id;
    private String name;
    private String framework;
    private String frameworkDisplayName;
    private String description;
    private String leadAssessor;
    private String leadAssessorUserId;
    private int evaluatedControlCount;
    private int passedControlCount;
    private int failedControlCount;
    private int identifiedGapCount;
    private Double complianceScore;
    private String status;
    private String targetDate;
    private String completedAt;
    private String createdAt;
    private String updatedAt;
}
