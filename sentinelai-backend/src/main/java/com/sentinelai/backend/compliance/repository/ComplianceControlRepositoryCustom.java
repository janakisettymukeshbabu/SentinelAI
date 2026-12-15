package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ComplianceControlRepositoryCustom {

    Page<ComplianceControl> search(ComplianceFramework framework,
                                    ControlStatus status,
                                    String category,
                                    String searchText,
                                    Pageable pageable);

    /** Count of embedded evidence entries (across all non-deleted controls) with status=pending_review. */
    long countPendingEvidence();
}
