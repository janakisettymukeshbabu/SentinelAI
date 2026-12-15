package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.model.GapStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ComplianceGapRepositoryCustom {

    Page<ComplianceGap> search(ComplianceFramework framework,
                                GapSeverity severity,
                                GapStatus status,
                                String controlId,
                                String searchText,
                                Pageable pageable);
}
