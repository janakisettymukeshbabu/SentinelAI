package com.sentinelai.backend.risk.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.model.RiskStatus;

public interface RiskRepository extends BaseRepository<Risk>, RiskRepositoryCustom {

    long countByDeletedFalseAndLevel(RiskLevel level);

    long countByDeletedFalseAndStatus(RiskStatus status);

    long countByDeletedFalseAndLevelIn(java.util.Collection<RiskLevel> levels);
}
