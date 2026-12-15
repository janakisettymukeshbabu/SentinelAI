package com.sentinelai.backend.remediation.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "remediation_tasks")
@CompoundIndexes({
        @CompoundIndex(name = "assignee_status_idx", def = "{'assigneeId': 1, 'status': 1}"),
        @CompoundIndex(name = "source_entity_idx", def = "{'sourceEntityType': 1, 'sourceEntityId': 1}"),
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}"),
        @CompoundIndex(name = "dueDate_idx", def = "{'dueDate': 1}")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemediationTask extends BaseEntity {

    @Indexed(unique = true)
    private String taskId;

    @Indexed
    private RemediationSourceType sourceEntityType;

    @Indexed
    private String sourceEntityId;

    private String sourceEntityName;

    private String primaryAssetId;

    private String title;

    private String description;

    @Indexed
    @Builder.Default
    private RemediationPriority priority = RemediationPriority.MEDIUM;

    @Indexed
    @Builder.Default
    private RemediationStatus status = RemediationStatus.ASSIGNED;

    @Indexed
    private String assigneeId;

    private String assignedByUserId;

    private Instant dueDate;

    private String resolutionSummary;

    private String verificationNotes;

    private String verifiedByUserId;

    private Instant resolvedAt;

    private Instant verifiedAt;

    private Instant closedAt;

    @Builder.Default
    private List<RemediationTimelineEvent> timeline = new ArrayList<>();

    @Builder.Default
    private List<String> evidenceUrls = new ArrayList<>();
}
