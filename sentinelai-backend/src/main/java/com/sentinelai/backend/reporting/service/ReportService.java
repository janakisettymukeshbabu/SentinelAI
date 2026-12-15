package com.sentinelai.backend.reporting.service;

import com.sentinelai.backend.reporting.dto.request.CreateReportRequest;
import com.sentinelai.backend.reporting.dto.request.ReportFilterRequest;
import com.sentinelai.backend.reporting.dto.response.PostureTrendPointResponse;
import com.sentinelai.backend.reporting.dto.response.ReportKpiResponse;
import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.dto.response.RiskDistributionSliceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ReportService {

    ReportResponse generate(CreateReportRequest request, String requestedByUserId);

    ReportResponse getById(String id);

    Page<ReportResponse> search(ReportFilterRequest filter, Pageable pageable);

    void delete(String id);

    List<ReportKpiResponse> getKpis();

    List<RiskDistributionSliceResponse> getRiskDistribution();

    List<PostureTrendPointResponse> getPostureTrend();
}
