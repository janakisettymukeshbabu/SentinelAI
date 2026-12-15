package com.sentinelai.backend.risk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code Risk} exactly (see {@code src/types/risk.types.ts}).
 * {@code identifiedAt}/{@code updatedAt} are sourced from
 * {@code BaseEntity.createdAt}/{@code updatedAt} - see the {@code Risk}
 * entity Javadoc.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "Risk")
public class RiskResponse {

    private String id;
    private String title;
    private String description;
    private String category;
    private String status;
    private String level;
    private int likelihood;
    private int impact;
    private double riskScore;
    private Double residualRisk;
    private String owner;
    private String department;
    private List<String> tags;
    private List<String> affectedAssets;
    private List<RiskTreatmentDto> treatments;
    private String identifiedAt;
    private String reviewDate;
    private String updatedAt;
    private RiskPredictionDto aiPrediction;
}
