package com.sentinelai.backend.soc.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.soc.model.SecurityEvent;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatStatus;

import java.time.Instant;

public interface SecurityEventRepository extends BaseRepository<SecurityEvent>, SecurityEventRepositoryCustom {

    long countByDeletedFalseAndStatus(ThreatStatus status);

    long countByDeletedFalseAndSeverity(ThreatSeverity severity);

    long countByDeletedFalseAndStatusAndCreatedAtAfter(ThreatStatus status, Instant after);

    long countByDeletedFalseAndCreatedAtAfter(Instant after);
}
