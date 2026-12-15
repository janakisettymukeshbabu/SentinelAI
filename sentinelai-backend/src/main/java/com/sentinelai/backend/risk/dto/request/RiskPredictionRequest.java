package com.sentinelai.backend.risk.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.risk.model.RiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** No prediction is computed by this module - see {@code RiskPrediction}'s Javadoc. */
@Getter
@Setter
@Schema(name = "RiskPredictionRequest")
public class RiskPredictionRequest {

    @NotBlank(message = "Predicted level is required")
    @ValidEnum(enumClass = RiskLevel.class, caseSensitive = false, message = "Invalid predicted level")
    private String predictedLevel;

    @DecimalMin(value = "0.0", message = "Confidence must be between 0.0 and 1.0")
    @DecimalMax(value = "1.0", message = "Confidence must be between 0.0 and 1.0")
    private double confidence;

    @NotBlank(message = "Timeframe is required")
    private String timeframe;

    private List<String> factors;
}
