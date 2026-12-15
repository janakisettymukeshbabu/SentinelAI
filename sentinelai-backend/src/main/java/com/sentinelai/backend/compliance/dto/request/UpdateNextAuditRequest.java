package com.sentinelai.backend.compliance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "UpdateNextAuditRequest")
public class UpdateNextAuditRequest {

    @NotNull(message = "Next audit date is required")
    private Instant nextAudit;
}
