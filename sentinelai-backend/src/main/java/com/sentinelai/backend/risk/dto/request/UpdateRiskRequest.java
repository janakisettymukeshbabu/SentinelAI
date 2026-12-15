package com.sentinelai.backend.risk.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.model.RiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Every field is optional - {@code null} means "leave unchanged". Status is
 * excluded here; use {@code PATCH /{id}/status}. When either
 * {@code likelihood} or {@code impact} is supplied, {@code riskScore} (and,
 * unless {@code level} is also explicitly supplied, {@code level}) is
 * recomputed - see {@code RiskServiceImpl}.
 */
@Getter
@Setter
@Schema(name = "UpdateRiskRequest")
public class UpdateRiskRequest {

    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String description;

    @ValidEnum(enumClass = RiskCategory.class, caseSensitive = false, message = "Invalid category")
    private String category;

    @ValidEnum(enumClass = RiskLevel.class, caseSensitive = false, message = "Invalid level")
    private String level;

    @Min(value = 1, message = "Likelihood must be between 1 and 5")
    @Max(value = 5, message = "Likelihood must be between 1 and 5")
    private Integer likelihood;

    @Min(value = 1, message = "Impact must be between 1 and 5")
    @Max(value = 5, message = "Impact must be between 1 and 5")
    private Integer impact;

    private Double residualRisk;

    private String owner;

    private String department;

    private List<String> tags;

    private List<String> affectedAssets;

    @Valid
    private List<RiskTreatmentRequest> treatments;

    private Instant reviewDate;

    @Valid
    private RiskPredictionRequest aiPrediction;
}
