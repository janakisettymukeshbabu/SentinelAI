package com.sentinelai.backend.incident.repository;

import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentCategory;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Deliberately accepts typed, already-parsed filter values rather than the
 * {@code IncidentFilterRequest} DTO directly - keeping the repository layer
 * free of any dependency on the web/DTO layer. {@code IncidentServiceImpl}
 * is responsible for parsing the DTO's raw strings into these enums.
 */
public interface IncidentRepositoryCustom {

    Page<Incident> search(IncidentSeverity severity,
                           IncidentStatus status,
                           IncidentCategory category,
                           String assigneeId,
                           Boolean assigned,
                           String reporterId,
                           String affectedAsset,
                           String searchText,
                           Pageable pageable);

    /** Average of {@code metrics.mttr} across resolved, non-deleted incidents; 0 if none have a value. */
    double averageMttr();
}
