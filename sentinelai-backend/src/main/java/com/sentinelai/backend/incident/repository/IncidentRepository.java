package com.sentinelai.backend.incident.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;

public interface IncidentRepository extends BaseRepository<Incident>, IncidentRepositoryCustom {

    long countByDeletedFalseAndStatus(IncidentStatus status);

    long countByDeletedFalseAndSeverity(IncidentSeverity severity);

    long countByDeletedFalseAndStatusIn(java.util.Collection<IncidentStatus> statuses);

    long countByDeletedFalseAndSeverityAndStatusIn(IncidentSeverity severity, java.util.Collection<IncidentStatus> statuses);

    long countByDeletedFalseAndStatusNotInAndDueDateBefore(java.util.Collection<IncidentStatus> terminalStatuses, java.time.Instant deadline);
}

