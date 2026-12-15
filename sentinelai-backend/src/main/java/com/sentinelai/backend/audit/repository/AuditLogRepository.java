package com.sentinelai.backend.audit.repository;

import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.model.AuditResult;
import com.sentinelai.backend.audit.model.AuditSeverity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;

public interface AuditLogRepository extends MongoRepository<AuditLog, String>, AuditLogRepositoryCustom {

    long countByTimestampAfter(Instant after);

    long countByResultAndTimestampAfter(AuditResult result, Instant after);

    long countBySeverityAndTimestampAfter(AuditSeverity severity, Instant after);
}
