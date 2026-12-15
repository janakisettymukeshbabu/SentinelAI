package com.sentinelai.backend.risk.dto.response;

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
@Schema(name = "RiskTreatment")
public class RiskTreatmentDto {

    private String id;
    private String type;
    private String description;
    private String status;
    private String owner;
    private String targetDate;
    private Double cost;
    private Double effectiveness;
}
