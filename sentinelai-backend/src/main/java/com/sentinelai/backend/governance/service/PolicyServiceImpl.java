package com.sentinelai.backend.governance.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.governance.dto.request.CreatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.PolicyFilterRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyRequest;
import com.sentinelai.backend.governance.dto.request.UpdatePolicyStatusRequest;
import com.sentinelai.backend.governance.dto.response.PolicyResponse;
import com.sentinelai.backend.governance.dto.response.PolicyStatisticsResponse;
import com.sentinelai.backend.governance.mapper.PolicyMapper;
import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;
import com.sentinelai.backend.governance.repository.PolicyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Default {@link PolicyService} implementation.
 *
 * <p><strong>Audit:</strong> mutating methods are annotated with
 * {@code @Auditable} - as of this module, these are no longer inert: see
 * {@code com.sentinelai.backend.audit.aspect.AuditLoggingAspect}, which now
 * intercepts every {@code @Auditable} call platform-wide and writes a real
 * {@code AuditLog} entry.</p>
 */
@Service
@RequiredArgsConstructor
public class PolicyServiceImpl implements PolicyService {

    private final PolicyRepository policyRepository;
    private final PolicyMapper policyMapper;
    private final com.sentinelai.backend.compliance.repository.ComplianceControlRepository controlRepository;

    @Override
    @Auditable(action = "POLICY_CREATED", entityType = "Policy")
    public PolicyResponse create(CreatePolicyRequest request) {
        Policy policy = policyMapper.toEntity(request);
        policy.setStatus(PolicyStatus.DRAFT);

        Policy saved = policyRepository.save(policy);
        return policyMapper.toResponse(saved);
    }

    @Override
    public PolicyResponse getById(String id) {
        return policyMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<PolicyResponse> search(PolicyFilterRequest filter, Pageable pageable) {
        PolicyStatus status = parseStatusOrNull(filter.getStatus());
        String category = PolicyFilterRequest.isBlankOrAll(filter.getCategory()) ? null : filter.getCategory();
        String search = PolicyFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<Policy> page = policyRepository.search(status, category, filter.getOverdueOnly(), search, pageable);
        return page.map(policyMapper::toResponse);
    }

    @Override
    @Auditable(action = "POLICY_UPDATED", entityType = "Policy")
    public PolicyResponse update(String id, UpdatePolicyRequest request) {
        Policy policy = findActiveOrThrow(id);
        policyMapper.updateEntityFromRequest(request, policy);
        Policy saved = policyRepository.save(policy);
        return policyMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "POLICY_DELETED", entityType = "Policy")
    public void delete(String id) {
        Policy policy = findActiveOrThrow(id);
        policy.setDeleted(true);
        policyRepository.save(policy);
    }

    @Override
    @Auditable(action = "POLICY_STATUS_CHANGED", entityType = "Policy")
    public PolicyResponse updateStatus(String id, UpdatePolicyStatusRequest request) {
        Policy policy = findActiveOrThrow(id);
        policy.setStatus(PolicyStatus.fromValue(request.getStatus()));

        Policy saved = policyRepository.save(policy);
        return policyMapper.toResponse(saved);
    }

    @Override
    public PolicyStatisticsResponse getStats() {
        long total = policyRepository.countByDeletedFalse();
        long active = policyRepository.countByDeletedFalseAndStatus(PolicyStatus.ACTIVE);
        long review = policyRepository.countByDeletedFalseAndStatus(PolicyStatus.REVIEW);
        long draft = policyRepository.countByDeletedFalseAndStatus(PolicyStatus.DRAFT);
        long overdue = policyRepository.countByDeletedFalseAndStatusAndNextReviewBefore(PolicyStatus.ACTIVE, Instant.now());

        return PolicyStatisticsResponse.builder()
                .total(total)
                .active(active)
                .review(review)
                .draft(draft)
                .overdue(overdue)
                .build();
    }

    @Override
    @Auditable(action = "POLICY_CONTROLS_LINKED", entityType = "Policy")
    public PolicyResponse linkControls(String id, java.util.List<String> controlIds) {
        Policy policy = findActiveOrThrow(id);
        if (controlIds == null) {
            controlIds = new java.util.ArrayList<>();
        }
        policy.setLinkedControlIds(controlIds);

        java.util.List<com.sentinelai.backend.compliance.model.ComplianceFramework> frameworks = new java.util.ArrayList<>();
        for (String ctrlId : controlIds) {
            controlRepository.findByIdAndDeletedFalse(ctrlId)
                    .or(() -> controlRepository.findByControlIdAndDeletedFalse(ctrlId))
                    .ifPresent(ctrl -> {
                        ctrl.setLinkedPolicyId(policy.getId());
                        ctrl.setLinkedPolicyTitle(policy.getTitle());
                        controlRepository.save(ctrl);
                        if (ctrl.getFramework() != null && !frameworks.contains(ctrl.getFramework())) {
                            frameworks.add(ctrl.getFramework());
                        }
                    });
        }
        policy.setLinkedFrameworks(frameworks);
        Policy saved = policyRepository.save(policy);
        return policyMapper.toResponse(saved);
    }

    // --- helpers ---

    private Policy findActiveOrThrow(String id) {
        return policyRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Policy", id));
    }

    private PolicyStatus parseStatusOrNull(String value) {
        if (PolicyFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return PolicyStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }
}
