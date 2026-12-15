package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.compliance.dto.request.ControlFilterRequest;
import com.sentinelai.backend.compliance.dto.request.CreateControlRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ComplianceControlService {

    ComplianceControlResponse create(CreateControlRequest request);

    ComplianceControlResponse getById(String id);

    Page<ComplianceControlResponse> search(ControlFilterRequest filter, Pageable pageable);

    ComplianceControlResponse update(String id, UpdateControlRequest request);

    ComplianceControlResponse evaluate(String id, com.sentinelai.backend.compliance.dto.request.EvaluateControlRequest request, String actorId);

    void delete(String id);
}
