package com.sentinelai.backend.remediation.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRemediationTaskRequest {

    @NotBlank(message = "Source entity type is required (VULNERABILITY, RISK, COMPLIANCE_GAP)")
    private String sourceEntityType;

    @NotBlank(message = "Source entity ID is required")
    private String sourceEntityId;

    private String sourceEntityName;

    private String primaryAssetId;

    @NotBlank(message = "Task title is required")
    @Size(min = 3, max = 200, message = "Title must be between 3 and 200 characters")
    private String title;

    private String description;

    private String priority; // critical, high, medium, low

    @NotBlank(message = "Assignee ID is required")
    private String assigneeId;

    private Instant dueDate;
}
