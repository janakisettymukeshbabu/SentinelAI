package com.sentinelai.backend.compliance.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Persisted compliance assessment record representing an audit / evaluation of a
 * regulatory framework.
 */
@Document(collection = "compliance_assessments")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceAssessment extends BaseEntity {

    private String name;

    @Indexed
    private ComplianceFramework framework;

    private String description;

    private String leadAssessor;

    private String leadAssessorUserId;

    @Builder.Default
    private int evaluatedControlCount = 0;

    @Builder.Default
    private int passedControlCount = 0;

    @Builder.Default
    private int failedControlCount = 0;

    @Builder.Default
    private int identifiedGapCount = 0;

    @Builder.Default
    private Double complianceScore = 0.0;

    @Builder.Default
    private ComplianceStatus status = ComplianceStatus.IN_PROGRESS;

    private Instant targetDate;

    private Instant completedAt;
}
