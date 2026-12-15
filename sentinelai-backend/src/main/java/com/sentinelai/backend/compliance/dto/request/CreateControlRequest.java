package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Note: {@code score} is not settable here - it is always server-computed
 * from {@code status} when omitted (see {@code ComplianceControlServiceImpl}),
 * though an explicit value is honored if supplied (e.g. from a weighted
 * external assessment).
 */
@Getter
@Setter
@Schema(name = "CreateControlRequest")
public class CreateControlRequest {

    private String assessmentId;

    @NotBlank(message = "Control id is required")
    @Size(max = 50, message = "Control id must be at most 50 characters")
    private String controlId;

    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String linkedPolicyId;

    private String linkedPolicyTitle;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Framework is required")
    @ValidEnum(enumClass = ComplianceFramework.class, message = "Invalid framework")
    private String framework;

    @NotBlank(message = "Category is required")
    private String category;

    @ValidEnum(enumClass = ControlStatus.class, caseSensitive = false, message = "Invalid status")
    private String status;

    private String owner;

    @Valid
    private List<EvidenceRequest> evidence;

    private List<String> gaps;

    private String remediationPlan;

    private Instant lastAssessed;

    private Instant nextReview;

    @NotNull(message = "Weight is required")
    @Positive(message = "Weight must be positive")
    private Double weight;

    private Double score;
}
