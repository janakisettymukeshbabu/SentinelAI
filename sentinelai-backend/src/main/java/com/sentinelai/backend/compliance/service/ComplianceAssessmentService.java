package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.compliance.dto.request.CreateAssessmentRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.model.ComplianceFramework;

import java.util.List;

public interface ComplianceAssessmentService {

    ComplianceAssessmentResponse create(CreateAssessmentRequest request);

    List<ComplianceAssessmentResponse> getAll(ComplianceFramework framework);

    ComplianceAssessmentResponse getById(String id);

    ComplianceAssessmentResponse recalculateScore(String id);
}
