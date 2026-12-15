package com.sentinelai.backend.governance.service;

import com.sentinelai.backend.governance.dto.request.CreatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.PolicyFilterRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyStatusRequest;
import com.sentinelai.backend.governance.dto.response.PolicyResponse;
import com.sentinelai.backend.governance.dto.response.PolicyStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PolicyService {

    PolicyResponse create(CreatePolicyRequest request);

    PolicyResponse getById(String id);

    Page<PolicyResponse> search(PolicyFilterRequest filter, Pageable pageable);

    PolicyResponse update(String id, UpdatePolicyRequest request);

    void delete(String id);

    PolicyResponse updateStatus(String id, UpdatePolicyStatusRequest request);

    PolicyResponse linkControls(String id, java.util.List<String> controlIds);

    PolicyStatisticsResponse getStats();
}
