package com.sentinelai.backend.risk.service;

import com.sentinelai.backend.risk.dto.request.CreateRiskRequest;
import com.sentinelai.backend.risk.dto.request.RiskFilterRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskStatusRequest;
import com.sentinelai.backend.risk.dto.response.RiskMatrixCellResponse;
import com.sentinelai.backend.risk.dto.response.RiskResponse;
import com.sentinelai.backend.risk.dto.response.RiskStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface RiskService {

    RiskResponse create(CreateRiskRequest request);

    RiskResponse getById(String id);

    Page<RiskResponse> search(RiskFilterRequest filter, Pageable pageable);

    RiskResponse update(String id, UpdateRiskRequest request);

    void delete(String id);

    RiskResponse updateStatus(String id, UpdateRiskStatusRequest request);

    RiskStatisticsResponse getStats();

    List<RiskMatrixCellResponse> getMatrix();
}
