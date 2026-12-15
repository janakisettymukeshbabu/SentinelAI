package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.compliance.dto.request.CreateAssessmentRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.model.ComplianceAssessment;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceFrameworkAudit;
import com.sentinelai.backend.compliance.model.ComplianceStatus;
import com.sentinelai.backend.compliance.model.FrameworkDisplay;
import com.sentinelai.backend.compliance.repository.ComplianceAssessmentRepository;
import com.sentinelai.backend.compliance.repository.ComplianceFrameworkAuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ComplianceAssessmentServiceImpl implements ComplianceAssessmentService {

    private final ComplianceAssessmentRepository assessmentRepository;
    private final ComplianceFrameworkAuditRepository frameworkAuditRepository;
    private final com.sentinelai.backend.compliance.repository.ComplianceControlRepository controlRepository;
    private final com.sentinelai.backend.compliance.repository.ComplianceGapRepository gapRepository;

    @Override
    @Auditable(action = "COMPLIANCE_ASSESSMENT_CREATED", entityType = "ComplianceAssessment")
    public ComplianceAssessmentResponse create(CreateAssessmentRequest request) {
        ComplianceFramework framework = ComplianceFramework.fromValue(request.getFramework());

        ComplianceAssessment assessment = ComplianceAssessment.builder()
                .name(request.getName().trim())
                .framework(framework)
                .description(request.getDescription())
                .leadAssessor(request.getLeadAssessor())
                .leadAssessorUserId(request.getLeadAssessorUserId())
                .status(ComplianceStatus.IN_PROGRESS)
                .targetDate(request.getTargetDate())
                .evaluatedControlCount(0)
                .passedControlCount(0)
                .failedControlCount(0)
                .identifiedGapCount(0)
                .complianceScore(0.0)
                .build();

        ComplianceAssessment saved = assessmentRepository.save(assessment);

        if (request.getTargetDate() != null) {
            ComplianceFrameworkAudit audit = frameworkAuditRepository.findById(framework.name())
                    .orElse(ComplianceFrameworkAudit.builder().id(framework.name()).framework(framework).build());
            audit.setNextAudit(request.getTargetDate());
            audit.setUpdatedAt(Instant.now());
            frameworkAuditRepository.save(audit);
        }

        return toResponse(saved);
    }

    @Override
    public List<ComplianceAssessmentResponse> getAll(ComplianceFramework framework) {
        List<ComplianceAssessment> list = (framework == null)
                ? assessmentRepository.findAllByDeletedFalseOrderByCreatedAtDesc()
                : assessmentRepository.findAllByDeletedFalseAndFrameworkOrderByCreatedAtDesc(framework);

        return list.stream().map(this::toResponse).toList();
    }

    @Override
    public ComplianceAssessmentResponse getById(String id) {
        ComplianceAssessment assessment = assessmentRepository.findById(id)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Compliance assessment not found with id: " + id));

        return toResponse(assessment);
    }

    @Override
    @Auditable(action = "COMPLIANCE_SCORE_RECALCULATED", entityType = "ComplianceAssessment")
    public ComplianceAssessmentResponse recalculateScore(String id) {
        ComplianceAssessment assessment = assessmentRepository.findById(id)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Compliance assessment not found with id: " + id));

        List<com.sentinelai.backend.compliance.model.ComplianceControl> controls =
                controlRepository.findAllByDeletedFalseAndAssessmentId(id);

        int evaluated = 0;
        int passed = 0;
        int failed = 0;

        for (com.sentinelai.backend.compliance.model.ComplianceControl c : controls) {
            com.sentinelai.backend.compliance.model.ControlStatus cs = c.getStatus();
            if (cs != null && cs != com.sentinelai.backend.compliance.model.ControlStatus.NOT_APPLICABLE) {
                evaluated++;
                if (cs == com.sentinelai.backend.compliance.model.ControlStatus.IMPLEMENTED) {
                    passed++;
                } else if (cs == com.sentinelai.backend.compliance.model.ControlStatus.NOT_IMPLEMENTED
                        || cs == com.sentinelai.backend.compliance.model.ControlStatus.PARTIAL) {
                    failed++;
                }
            }
        }

        double score = evaluated > 0 ? ((double) passed / evaluated) * 100.0 : 0.0;
        int gapsCount = (int) gapRepository.countByDeletedFalseAndAssessmentId(id);

        assessment.setEvaluatedControlCount(evaluated);
        assessment.setPassedControlCount(passed);
        assessment.setFailedControlCount(failed);
        assessment.setIdentifiedGapCount(gapsCount);
        assessment.setComplianceScore(score);

        if (evaluated > 0 && passed == evaluated) {
            assessment.setStatus(ComplianceStatus.COMPLIANT);
            if (assessment.getCompletedAt() == null) {
                assessment.setCompletedAt(Instant.now());
            }
        } else if (evaluated > 0) {
            if (passed > 0 && failed > 0) {
                assessment.setStatus(ComplianceStatus.PARTIAL);
            } else if (failed > 0) {
                assessment.setStatus(ComplianceStatus.NON_COMPLIANT);
            }
        }

        ComplianceAssessment saved = assessmentRepository.save(assessment);
        return toResponse(saved);
    }

    private ComplianceAssessmentResponse toResponse(ComplianceAssessment entity) {
        return ComplianceAssessmentResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .framework(entity.getFramework() != null ? entity.getFramework().getValue() : null)
                .frameworkDisplayName(entity.getFramework() != null ? FrameworkDisplay.displayNameFor(entity.getFramework()) : null)
                .description(entity.getDescription())
                .leadAssessor(entity.getLeadAssessor())
                .leadAssessorUserId(entity.getLeadAssessorUserId())
                .evaluatedControlCount(entity.getEvaluatedControlCount())
                .passedControlCount(entity.getPassedControlCount())
                .failedControlCount(entity.getFailedControlCount())
                .identifiedGapCount(entity.getIdentifiedGapCount())
                .complianceScore(entity.getComplianceScore())
                .status(entity.getStatus() != null ? entity.getStatus().getValue() : ComplianceStatus.IN_PROGRESS.getValue())
                .targetDate(entity.getTargetDate() != null ? entity.getTargetDate().toString() : null)
                .completedAt(entity.getCompletedAt() != null ? entity.getCompletedAt().toString() : null)
                .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null)
                .updatedAt(entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null)
                .build();
    }
}
