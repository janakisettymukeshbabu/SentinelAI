package com.sentinelai.backend.risk.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.risk.model.TreatmentStatus;
import com.sentinelai.backend.risk.model.TreatmentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "RiskTreatmentRequest")
public class RiskTreatmentRequest {

    @NotBlank(message = "Treatment type is required")
    @ValidEnum(enumClass = TreatmentType.class, caseSensitive = false, message = "Invalid treatment type")
    private String type;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Treatment status is required")
    @ValidEnum(enumClass = TreatmentStatus.class, caseSensitive = false, message = "Invalid treatment status")
    private String status;

    private String owner;

    private Instant targetDate;

    private Double cost;

    private Double effectiveness;
}
