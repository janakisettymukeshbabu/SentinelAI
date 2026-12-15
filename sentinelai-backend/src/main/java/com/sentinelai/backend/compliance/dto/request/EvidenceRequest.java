package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.EvidenceStatus;
import com.sentinelai.backend.compliance.model.EvidenceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "EvidenceRequest")
public class EvidenceRequest {

    @NotBlank(message = "Evidence name is required")
    private String name;

    @NotBlank(message = "Evidence type is required")
    @ValidEnum(enumClass = EvidenceType.class, caseSensitive = false, message = "Invalid evidence type")
    private String type;

    @NotBlank(message = "Evidence status is required")
    @ValidEnum(enumClass = EvidenceStatus.class, caseSensitive = false, message = "Invalid evidence status")
    private String status;

    @NotBlank(message = "uploadedBy is required")
    private String uploadedBy;

    private Instant expiresAt;

    private String url;

    private String notes;
}
