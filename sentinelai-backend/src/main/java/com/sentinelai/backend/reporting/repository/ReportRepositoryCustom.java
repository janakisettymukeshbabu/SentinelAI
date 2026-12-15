package com.sentinelai.backend.reporting.repository;

import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.model.ReportStatus;
import com.sentinelai.backend.reporting.model.ReportType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Accepts typed, already-parsed filter values rather than the
 * {@code ReportFilterRequest} DTO directly - same convention as every other
 * module's custom repository fragment.
 */
public interface ReportRepositoryCustom {

    Page<Report> search(ReportType type,
                         ReportStatus status,
                         String searchText,
                         Pageable pageable);

    /**
     * The most recent COMPLETED reports (oldest first), for building the
     * posture-trend series from real historical {@code summary} snapshots -
     * see {@code ReportServiceImpl.getPostureTrend}.
     */
    List<Report> findRecentCompletedOldestFirst(int limit);
}
