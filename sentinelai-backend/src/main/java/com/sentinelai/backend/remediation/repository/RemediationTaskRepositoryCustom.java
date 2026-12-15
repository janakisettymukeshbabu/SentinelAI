package com.sentinelai.backend.remediation.repository;

import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RemediationTaskRepositoryCustom {

    Page<RemediationTask> search(
            RemediationStatus status,
            RemediationSourceType sourceType,
            String assigneeId,
            RemediationPriority priority,
            String search,
            Pageable pageable);
}
