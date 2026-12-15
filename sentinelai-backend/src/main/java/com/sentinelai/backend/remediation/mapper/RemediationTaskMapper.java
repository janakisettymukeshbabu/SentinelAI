package com.sentinelai.backend.remediation.mapper;

import com.sentinelai.backend.remediation.dto.request.CreateRemediationTaskRequest;
import com.sentinelai.backend.remediation.dto.response.RemediationTaskResponse;
import com.sentinelai.backend.remediation.dto.response.RemediationUserDto;
import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import com.sentinelai.backend.user.model.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class RemediationTaskMapper {

    public RemediationTask toEntity(CreateRemediationTaskRequest request) {
        if (request == null) {
            return null;
        }

        RemediationSourceType sourceType = RemediationSourceType.fromValue(request.getSourceEntityType());
        RemediationPriority priority = request.getPriority() != null && !request.getPriority().isBlank()
                ? RemediationPriority.fromValue(request.getPriority())
                : RemediationPriority.MEDIUM;

        return RemediationTask.builder()
                .sourceEntityType(sourceType)
                .sourceEntityId(request.getSourceEntityId().trim())
                .sourceEntityName(request.getSourceEntityName() != null ? request.getSourceEntityName().trim() : null)
                .primaryAssetId(request.getPrimaryAssetId() != null ? request.getPrimaryAssetId().trim() : null)
                .title(request.getTitle().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .priority(priority)
                .status(RemediationStatus.ASSIGNED)
                .assigneeId(request.getAssigneeId().trim())
                .dueDate(request.getDueDate())
                .timeline(new ArrayList<>())
                .evidenceUrls(new ArrayList<>())
                .build();
    }

    public RemediationTaskResponse toResponse(
            RemediationTask entity,
            RemediationUserDto assignee,
            RemediationUserDto assignedBy,
            RemediationUserDto verifiedBy) {

        if (entity == null) {
            return null;
        }

        return RemediationTaskResponse.builder()
                .id(entity.getId())
                .taskId(entity.getTaskId())
                .sourceEntityType(entity.getSourceEntityType())
                .sourceEntityId(entity.getSourceEntityId())
                .sourceEntityName(entity.getSourceEntityName())
                .primaryAssetId(entity.getPrimaryAssetId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .priority(entity.getPriority())
                .status(entity.getStatus())
                .assigneeId(entity.getAssigneeId())
                .assignee(assignee)
                .assignedByUserId(entity.getAssignedByUserId())
                .assignedBy(assignedBy)
                .dueDate(entity.getDueDate())
                .resolutionSummary(entity.getResolutionSummary())
                .verificationNotes(entity.getVerificationNotes())
                .verifiedByUserId(entity.getVerifiedByUserId())
                .verifiedBy(verifiedBy)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .resolvedAt(entity.getResolvedAt())
                .verifiedAt(entity.getVerifiedAt())
                .closedAt(entity.getClosedAt())
                .timeline(entity.getTimeline() != null ? entity.getTimeline() : new ArrayList<>())
                .evidenceUrls(entity.getEvidenceUrls() != null ? entity.getEvidenceUrls() : new ArrayList<>())
                .build();
    }

    public RemediationUserDto toUserDto(User user) {
        if (user == null) {
            return null;
        }
        return RemediationUserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole() != null ? user.getRole().getValue() : null)
                .avatar(user.getAvatar())
                .department(user.getDepartment())
                .status(user.getStatus() != null ? user.getStatus().name().toLowerCase() : null)
                .build();
    }
}
