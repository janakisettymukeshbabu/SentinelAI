package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceFrameworkAudit;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ComplianceFrameworkAuditRepository extends MongoRepository<ComplianceFrameworkAudit, String> {
}
