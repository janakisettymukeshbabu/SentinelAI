package com.sentinelai.backend.risk.repository;

import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.model.RiskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Accepts typed, already-parsed filter values rather than the
 * {@code RiskFilterRequest} DTO directly - keeping the repository layer free
 * of any dependency on the web/DTO layer, same convention as the Incident/
 * Vulnerability modules.
 */
public interface RiskRepositoryCustom {

    Page<Risk> search(RiskCategory category,
                       RiskStatus status,
                       RiskLevel level,
                       String owner,
                       String affectedAsset,
                       String searchText,
                       Pageable pageable);

    /** One row per non-deleted risk's (likelihood, impact) pair, for building the 5x5 risk matrix. */
    List<RiskMatrixRow> findMatrixRows();

    double averageRiskScore();

    record RiskMatrixRow(int likelihood, int impact, RiskLevel level, String riskId) {
    }
}
