package com.sentinelai.backend.remediation.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RemediationTaskRepository extends BaseRepository<RemediationTask>, RemediationTaskRepositoryCustom {

    Optional<RemediationTask> findByTaskIdAndDeletedFalse(String taskId);

    List<RemediationTask> findByAssigneeIdAndDeletedFalseOrderByCreatedAtDesc(String assigneeId);

    Page<RemediationTask> findByAssigneeIdAndDeletedFalse(String assigneeId, Pageable pageable);

    Page<RemediationTask> findByAssigneeId(String assigneeId, Pageable pageable);

    Optional<RemediationTask> findBySourceEntityTypeAndSourceEntityIdAndStatusNot(
            com.sentinelai.backend.remediation.model.RemediationSourceType sourceEntityType,
            String sourceEntityId,
            RemediationStatus status);

    long countByAssigneeIdAndDeletedFalseAndStatusIn(String assigneeId, Collection<RemediationStatus> statuses);

    long countByDeletedFalseAndStatus(RemediationStatus status);

    long countByStatus(RemediationStatus status);

    long countByPriority(com.sentinelai.backend.remediation.model.RemediationPriority priority);

    long countBySourceEntityType(com.sentinelai.backend.remediation.model.RemediationSourceType sourceEntityType);

    long countByStatusInAndDueDateBefore(Collection<RemediationStatus> statuses, Instant deadline);

    long countByDeletedFalseAndStatusNotInAndDueDateBefore(Collection<RemediationStatus> terminalStatuses, Instant deadline);

    long countByDeletedFalseAndStatusNotIn(Collection<RemediationStatus> statuses);
}
