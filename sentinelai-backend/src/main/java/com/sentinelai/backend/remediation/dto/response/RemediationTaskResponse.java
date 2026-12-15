package com.sentinelai.backend.remediation.dto.response;

import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTimelineEvent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemediationTaskResponse {

    private String id;
    private String taskId;
    private RemediationSourceType sourceEntityType;
    private String sourceEntityId;
    private String sourceEntityName;
    private String primaryAssetId;
    private String title;
    private String description;
    private RemediationPriority priority;
    private RemediationStatus status;

    private String assigneeId;
    private RemediationUserDto assignee;

    private String assignedByUserId;
    private RemediationUserDto assignedBy;

    private Instant dueDate;
    private String resolutionSummary;
    private String verificationNotes;

    private String verifiedByUserId;
    private RemediationUserDto verifiedBy;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
    private Instant verifiedAt;
    private Instant closedAt;

    private List<RemediationTimelineEvent> timeline;
    private List<String> evidenceUrls;
}
