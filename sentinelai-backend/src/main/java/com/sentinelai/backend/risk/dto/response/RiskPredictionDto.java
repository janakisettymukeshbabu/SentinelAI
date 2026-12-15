package com.sentinelai.backend.risk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RiskPrediction")
public class RiskPredictionDto {

    private String predictedLevel;
    private double confidence;
    private String timeframe;
    private List<String> factors;
}
