package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.dto.request.ControlFilterRequest;
import com.sentinelai.backend.compliance.dto.request.CreateControlRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateControlRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceControlResponse;
import com.sentinelai.backend.compliance.mapper.ComplianceControlMapper;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.repository.ComplianceControlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Default {@link ComplianceControlService} implementation.
 *
 * <p><strong>Audit:</strong> mutating methods are annotated with
 * {@code @Auditable} - the Module 0 marker, inert until the future Audit &amp;
 * Governance module adds an interceptor, same convention as every other
 * business module so far.</p>
 */
@Service
@RequiredArgsConstructor
public class ComplianceControlServiceImpl implements ComplianceControlService {

    private static final String SEQUENCE_NAME = "compliance_control_seq";
    private static final String ID_PREFIX = "CTRL";

    private final ComplianceControlRepository controlRepository;
    private final ComplianceControlMapper controlMapper;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final ComplianceGapService gapService;
    private final ComplianceAssessmentService assessmentService;

    @Override
    @Auditable(action = "COMPLIANCE_CONTROL_CREATED", entityType = "ComplianceControl")
    public ComplianceControlResponse create(CreateControlRequest request) {
        ComplianceControl control = controlMapper.toEntity(request);
        control.setId(sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX));
        if (control.getScore() == null) {
            control.setScore(defaultScoreFor(control.getStatus()));
        }

        ComplianceControl saved = controlRepository.save(control);
        return controlMapper.toResponse(saved);
    }

    @Override
    public ComplianceControlResponse getById(String id) {
        return controlMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<ComplianceControlResponse> search(ControlFilterRequest filter, Pageable pageable) {
        ComplianceFramework framework = parseFrameworkOrNull(filter.getFramework());
        ControlStatus status = parseStatusOrNull(filter.getStatus());
        String category = ControlFilterRequest.isBlankOrAll(filter.getCategory()) ? null : filter.getCategory();
        String search = ControlFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<ComplianceControl> page = controlRepository.search(framework, status, category, search, pageable);
        return page.map(controlMapper::toResponse);
    }

    @Override
    @Auditable(action = "COMPLIANCE_CONTROL_UPDATED", entityType = "ComplianceControl")
    public ComplianceControlResponse update(String id, UpdateControlRequest request) {
        ComplianceControl control = findActiveOrThrow(id);
        boolean statusChanging = request.getStatus() != null;

        controlMapper.updateEntityFromRequest(request, control);

        if (statusChanging && request.getScore() == null) {
            control.setScore(defaultScoreFor(control.getStatus()));
        }

        ComplianceControl saved = controlRepository.save(control);
        return controlMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "COMPLIANCE_CONTROL_DELETED", entityType = "ComplianceControl")
    public void delete(String id) {
        ComplianceControl control = findActiveOrThrow(id);
        control.setDeleted(true);
        controlRepository.save(control);
    }

    @Override
    @Auditable(action = "COMPLIANCE_CONTROL_EVALUATED", entityType = "ComplianceControl")
    public ComplianceControlResponse evaluate(String id, com.sentinelai.backend.compliance.dto.request.EvaluateControlRequest request, String actorId) {
        ComplianceControl control = findActiveOrThrow(id);
        ControlStatus newStatus = ControlStatus.fromValue(request.getStatus());

        if (request.getAssessmentId() != null && !request.getAssessmentId().isBlank()) {
            control.setAssessmentId(request.getAssessmentId().trim());
        }
        if (request.getRemediationPlan() != null) {
            control.setRemediationPlan(request.getRemediationPlan().trim());
        }

        control.setStatus(newStatus);
        control.setScore(defaultScoreFor(newStatus));
        control.setLastAssessed(java.time.Instant.now());

        if (newStatus == ControlStatus.NOT_IMPLEMENTED || newStatus == ControlStatus.PARTIAL) {
            com.sentinelai.backend.compliance.dto.request.CreateGapRequest gapReq =
                    new com.sentinelai.backend.compliance.dto.request.CreateGapRequest();
            gapReq.setAssessmentId(control.getAssessmentId());
            gapReq.setControlId(control.getControlId() != null ? control.getControlId() : control.getId());
            gapReq.setFramework(control.getFramework() != null ? control.getFramework().getValue() : null);
            gapReq.setTitle(request.getGapTitle() != null && !request.getGapTitle().isBlank()
                    ? request.getGapTitle().trim()
                    : "Non-compliant control: " + (control.getTitle() != null ? control.getTitle() : control.getControlId()));
            gapReq.setDescription(request.getGapDescription() != null && !request.getGapDescription().isBlank()
                    ? request.getGapDescription().trim()
                    : (request.getNotes() != null && !request.getNotes().isBlank() ? request.getNotes().trim() : control.getDescription()));
            gapReq.setRemediation(request.getRemediationPlan() != null && !request.getRemediationPlan().isBlank()
                    ? request.getRemediationPlan().trim()
                    : "Remediate non-compliant control findings.");
            gapReq.setSeverity(request.getGapSeverity() != null && !request.getGapSeverity().isBlank()
                    ? request.getGapSeverity()
                    : "medium");
            gapReq.setOwner(request.getOwner() != null ? request.getOwner() : control.getOwner());
            gapReq.setDueDate(request.getDueDate() != null ? request.getDueDate() : java.time.Instant.now().plus(java.time.Duration.ofDays(30)));
            gapReq.setPolicyId(control.getLinkedPolicyId());

            com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse gap = gapService.create(gapReq);

            // Re-fetch control to ensure optimistic locking version is in sync after linkGapToControl
            control = findActiveOrThrow(id);
            control.setStatus(newStatus);
            control.setScore(defaultScoreFor(newStatus));
            control.setLastAssessed(java.time.Instant.now());
            if (request.getAssessmentId() != null && !request.getAssessmentId().isBlank()) {
                control.setAssessmentId(request.getAssessmentId().trim());
            }
            if (request.getRemediationPlan() != null) {
                control.setRemediationPlan(request.getRemediationPlan().trim());
            }
        }

        ComplianceControl saved = controlRepository.save(control);

        if (control.getAssessmentId() != null && !control.getAssessmentId().isBlank()) {
            try {
                assessmentService.recalculateScore(control.getAssessmentId());
            } catch (Exception e) {
                // Log and continue if assessment not found or score recalculation has issue
            }
        }

        return controlMapper.toResponse(saved);
    }

    // --- helpers ---

    private ComplianceControl findActiveOrThrow(String id) {
        return controlRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("ComplianceControl", id));
    }

    /**
     * Standard status-to-score mapping used whenever a caller doesn't supply
     * an explicit score: fully implemented controls score 100, partial
     * controls score 50, not-implemented controls score 0, and
     * not-applicable controls are excluded from scoring entirely (null).
     */
    private Double defaultScoreFor(ControlStatus status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case IMPLEMENTED -> 100.0;
            case PARTIAL -> 50.0;
            case NOT_IMPLEMENTED -> 0.0;
            case NOT_APPLICABLE -> null;
        };
    }

    private ComplianceFramework parseFrameworkOrNull(String value) {
        if (ControlFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ComplianceFramework.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid framework: " + value);
        }
    }

    private ControlStatus parseStatusOrNull(String value) {
        if (ControlFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ControlStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }
}
