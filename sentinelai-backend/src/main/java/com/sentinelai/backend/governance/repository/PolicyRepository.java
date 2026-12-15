package com.sentinelai.backend.governance.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;

import java.time.Instant;

public interface PolicyRepository extends BaseRepository<Policy>, PolicyRepositoryCustom {

    long countByDeletedFalseAndStatus(PolicyStatus status);

    long countByDeletedFalseAndStatusAndNextReviewBefore(PolicyStatus status, Instant before);
}
