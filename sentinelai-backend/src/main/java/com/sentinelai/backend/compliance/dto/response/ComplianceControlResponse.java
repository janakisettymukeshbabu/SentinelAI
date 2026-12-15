package com.sentinelai.backend.compliance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code ComplianceControl} exactly (see
 * {@code src/types/compliance.types.ts}).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ComplianceControl")
public class ComplianceControlResponse {

    private String id;
    private String assessmentId;
    private String controlId;
    private String title;
    private String linkedPolicyId;
    private String linkedPolicyTitle;
    private String description;
    private String framework;
    private String category;
    private String status;
    private String owner;
    private List<ComplianceEvidenceDto> evidence;
    private List<String> gaps;
    private String remediationPlan;
    private String lastAssessed;
    private String nextReview;
    private double weight;
    private Double score;
}
