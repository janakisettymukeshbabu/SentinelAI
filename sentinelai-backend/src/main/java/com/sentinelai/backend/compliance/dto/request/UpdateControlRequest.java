package com.sentinelai.backend.compliance.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/**
 * Every field is optional - {@code null} means "leave unchanged". When
 * {@code status} changes and {@code score} is not also explicitly supplied,
 * the score is recomputed from the new status - see
 * {@code ComplianceControlServiceImpl}.
 */
@Getter
@Setter
@Schema(name = "UpdateControlRequest")
public class UpdateControlRequest {

    private String assessmentId;

    @Size(max = 50, message = "Control id must be at most 50 characters")
    private String controlId;

    @Size(max = 300, message = "Title must be at most 300 characters")
    private String title;

    private String linkedPolicyId;

    private String linkedPolicyTitle;

    private String description;

    @ValidEnum(enumClass = ComplianceFramework.class, message = "Invalid framework")
    private String framework;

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

    @Positive(message = "Weight must be positive")
    private Double weight;

    private Double score;
}
