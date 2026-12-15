package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.compliance.dto.request.CreateGapRequest;
import com.sentinelai.backend.compliance.dto.request.GapFilterRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapStatusRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ComplianceGapService {

    ComplianceGapResponse create(CreateGapRequest request);

    ComplianceGapResponse getById(String id);

    Page<ComplianceGapResponse> search(GapFilterRequest filter, Pageable pageable);

    ComplianceGapResponse update(String id, UpdateGapRequest request);

    void delete(String id);

    ComplianceGapResponse updateStatus(String id, UpdateGapStatusRequest request);
}
