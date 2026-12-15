package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.compliance.dto.request.UpdateNextAuditRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceFrameworkSummaryResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceStatisticsResponse;
import com.sentinelai.backend.compliance.model.ComplianceFramework;

import java.util.List;

public interface ComplianceFrameworkService {

    List<ComplianceFrameworkSummaryResponse> getAllSummaries();

    ComplianceFrameworkSummaryResponse getSummary(ComplianceFramework framework);

    ComplianceFrameworkSummaryResponse updateNextAudit(ComplianceFramework framework, UpdateNextAuditRequest request);

    ComplianceStatisticsResponse getStats();
}
