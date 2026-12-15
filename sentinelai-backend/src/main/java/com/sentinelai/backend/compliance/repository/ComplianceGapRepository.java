package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapSeverity;

public interface ComplianceGapRepository extends BaseRepository<ComplianceGap>, ComplianceGapRepositoryCustom {

    long countByDeletedFalseAndSeverity(GapSeverity severity);

    long countByDeletedFalseAndFramework(ComplianceFramework framework);

    long countByDeletedFalseAndAssessmentId(String assessmentId);

    java.util.List<ComplianceGap> findByDeletedFalseAndAssessmentId(String assessmentId);

    java.util.List<ComplianceGap> findByDeletedFalseAndControlId(String controlId);

    long countByDeletedFalseAndControlIdAndStatusNot(String controlId, com.sentinelai.backend.compliance.model.GapStatus status);

    long countByDeletedFalseAndStatus(com.sentinelai.backend.compliance.model.GapStatus status);

    long countByDeletedFalseAndStatusNot(com.sentinelai.backend.compliance.model.GapStatus status);

    long countByDeletedFalseAndStatusNotAndDueDateBefore(com.sentinelai.backend.compliance.model.GapStatus status, java.time.Instant deadline);

    java.util.Optional<ComplianceGap> findByIdAndDeletedFalse(String id);
}
