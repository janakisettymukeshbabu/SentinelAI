package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;

import java.util.List;

public interface ComplianceControlRepository extends BaseRepository<ComplianceControl>, ComplianceControlRepositoryCustom {

    List<ComplianceControl> findAllByDeletedFalseAndFramework(ComplianceFramework framework);

    List<ComplianceControl> findAllByDeletedFalseAndAssessmentId(String assessmentId);

    long countByDeletedFalseAndAssessmentId(String assessmentId);

    long countByDeletedFalseAndFramework(ComplianceFramework framework);

    long countByDeletedFalseAndFrameworkAndStatus(ComplianceFramework framework, ControlStatus status);

    java.util.Optional<ComplianceControl> findByIdAndDeletedFalse(String id);

    java.util.Optional<ComplianceControl> findByControlIdAndDeletedFalse(String controlId);
}
