package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceAssessment;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplianceAssessmentRepository extends MongoRepository<ComplianceAssessment, String> {

    List<ComplianceAssessment> findAllByDeletedFalseOrderByCreatedAtDesc();

    List<ComplianceAssessment> findAllByDeletedFalseAndFrameworkOrderByCreatedAtDesc(ComplianceFramework framework);
}
