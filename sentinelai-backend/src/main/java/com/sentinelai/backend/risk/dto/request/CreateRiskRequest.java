package com.sentinelai.backend.risk.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.model.RiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Note: {@code status} is not settable here - every new risk starts as
 * {@code IDENTIFIED}. {@code riskScore} is never accepted from the client -
 * it is always server-computed as {@code likelihood * impact}; {@code level}
 * is optional and defaulted from the computed score when omitted - see
 * {@code RiskServiceImpl}.
 */
@Getter
@Setter
@Schema(name = "CreateRiskRequest")
public class CreateRiskRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Category is required")
    @ValidEnum(enumClass = RiskCategory.class, caseSensitive = false, message = "Invalid category")
    private String category;

    /** Optional - defaulted from the computed risk score when omitted. */
    @ValidEnum(enumClass = RiskLevel.class, caseSensitive = false, message = "Invalid level")
    private String level;

    @NotNull(message = "Likelihood is required")
    @Min(value = 1, message = "Likelihood must be between 1 and 5")
    @Max(value = 5, message = "Likelihood must be between 1 and 5")
    private Integer likelihood;

    @NotNull(message = "Impact is required")
    @Min(value = 1, message = "Impact must be between 1 and 5")
    @Max(value = 5, message = "Impact must be between 1 and 5")
    private Integer impact;

    private Double residualRisk;

    private String owner;

    private String department;

    private List<String> tags;

    /** Ids/names referencing assets in the Asset module - not validated for existence here. */
    private List<String> affectedAssets;

    @Valid
    private List<RiskTreatmentRequest> treatments;

    private Instant reviewDate;

    @Valid
    private RiskPredictionRequest aiPrediction;
}
