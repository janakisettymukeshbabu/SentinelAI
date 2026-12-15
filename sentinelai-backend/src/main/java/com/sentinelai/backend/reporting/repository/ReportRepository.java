package com.sentinelai.backend.reporting.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.reporting.model.Report;

public interface ReportRepository extends BaseRepository<Report>, ReportRepositoryCustom {
}
