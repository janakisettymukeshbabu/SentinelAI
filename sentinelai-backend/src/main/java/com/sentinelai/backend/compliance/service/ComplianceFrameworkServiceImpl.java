package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.compliance.dto.request.UpdateNextAuditRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceFrameworkSummaryResponse;
import com.sentinelai.backend.compliance.dto.response.ComplianceStatisticsResponse;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceFrameworkAudit;
import com.sentinelai.backend.compliance.model.ComplianceStatus;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.model.FrameworkDisplay;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.repository.ComplianceControlRepository;
import com.sentinelai.backend.compliance.repository.ComplianceFrameworkAuditRepository;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Default {@link ComplianceFrameworkService} implementation.
 *
 * <p>{@code ComplianceFrameworkSummary} is never persisted - every numeric
 * field is computed live from {@link ComplianceControl} (and
 * {@code ComplianceGap}) documents on every request, so it can never go
 * stale relative to the underlying controls. Only {@code nextAudit} is
 * genuinely settable data, stored in {@link ComplianceFrameworkAudit}
 * (upserted, keyed by framework name).</p>
 */
@Service
@RequiredArgsConstructor
public class ComplianceFrameworkServiceImpl implements ComplianceFrameworkService {

    private final ComplianceControlRepository controlRepository;
    private final ComplianceGapRepository gapRepository;
    private final ComplianceFrameworkAuditRepository frameworkAuditRepository;

    @Override
    public List<ComplianceFrameworkSummaryResponse> getAllSummaries() {
        return Arrays.stream(ComplianceFramework.values())
                .map(this::buildSummary)
                .toList();
    }

    @Override
    public ComplianceFrameworkSummaryResponse getSummary(ComplianceFramework framework) {
        return buildSummary(framework);
    }

    @Override
    @Auditable(action = "COMPLIANCE_FRAMEWORK_NEXT_AUDIT_UPDATED", entityType = "ComplianceFrameworkAudit")
    public ComplianceFrameworkSummaryResponse updateNextAudit(ComplianceFramework framework, UpdateNextAuditRequest request) {
        ComplianceFrameworkAudit audit = frameworkAuditRepository.findById(framework.name())
                .orElse(ComplianceFrameworkAudit.builder().id(framework.name()).framework(framework).build());

        audit.setNextAudit(request.getNextAudit());
        audit.setUpdatedAt(Instant.now());
        frameworkAuditRepository.save(audit);

        return buildSummary(framework);
    }

    @Override
    public ComplianceStatisticsResponse getStats() {
        List<ComplianceControl> allControls = Arrays.stream(ComplianceFramework.values())
                .flatMap(framework -> controlRepository.findAllByDeletedFalseAndFramework(framework).stream())
                .toList();

        long totalControls = allControls.size();
        long compliantControls = allControls.stream().filter(c -> c.getStatus() == ControlStatus.IMPLEMENTED).count();
        double overallScore = weightedAverageScore(allControls);

        long frameworksInUse = Arrays.stream(ComplianceFramework.values())
                .filter(framework -> controlRepository.countByDeletedFalseAndFramework(framework) > 0)
                .count();

        long criticalGaps = gapRepository.countByDeletedFalseAndSeverity(GapSeverity.CRITICAL);
        long evidencePending = controlRepository.countPendingEvidence();

        String nextAudit = frameworkAuditRepository.findAll().stream()
                .map(ComplianceFrameworkAudit::getNextAudit)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .map(Instant::toString)
                .orElse(null);

        return ComplianceStatisticsResponse.builder()
                .overallScore(overallScore)
                .compliantControls(compliantControls)
                .totalControls(totalControls)
                .frameworks(frameworksInUse)
                .criticalGaps(criticalGaps)
                .evidencePending(evidencePending)
                .nextAudit(nextAudit)
                .build();
    }

    // --- helpers ---

    private ComplianceFrameworkSummaryResponse buildSummary(ComplianceFramework framework) {
        List<ComplianceControl> controls = controlRepository.findAllByDeletedFalseAndFramework(framework);

        int totalControls = controls.size();
        int implementedControls = (int) controls.stream().filter(c -> c.getStatus() == ControlStatus.IMPLEMENTED).count();
        int partialControls = (int) controls.stream().filter(c -> c.getStatus() == ControlStatus.PARTIAL).count();
        long gapControls = gapRepository.countByDeletedFalseAndFramework(framework);

        double score = weightedAverageScore(controls);
        ComplianceStatus status = deriveStatus(totalControls, score);

        String lastAssessed = controls.stream()
                .map(ComplianceControl::getLastAssessed)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .map(Instant::toString)
                .orElse(null);

        String nextAudit = frameworkAuditRepository.findById(framework.name())
                .map(ComplianceFrameworkAudit::getNextAudit)
                .filter(Objects::nonNull)
                .map(Instant::toString)
                .orElse(null);

        return ComplianceFrameworkSummaryResponse.builder()
                .framework(framework.getValue())
                .displayName(FrameworkDisplay.displayNameFor(framework))
                .status(status.getValue())
                .score(score)
                .totalControls(totalControls)
                .implementedControls(implementedControls)
                .partialControls(partialControls)
                .gapControls((int) gapControls)
                .lastAssessed(lastAssessed)
                .nextAudit(nextAudit)
                .icon(FrameworkDisplay.iconFor(framework))
                .build();
    }

    /**
     * Weight-weighted average of every control's {@code score}, skipping
     * controls with a {@code null} score (not-applicable controls are
     * excluded from scoring entirely - see {@code ComplianceControlServiceImpl}).
     * Returns 0 when there are no scoreable controls.
     */
    private double weightedAverageScore(List<ComplianceControl> controls) {
        double totalWeight = 0.0;
        double weightedSum = 0.0;

        for (ComplianceControl control : controls) {
            if (control.getScore() == null) {
                continue;
            }
            double weight = control.getWeight() > 0 ? control.getWeight() : 1.0;
            weightedSum += control.getScore() * weight;
            totalWeight += weight;
        }

        return totalWeight == 0.0 ? 0.0 : weightedSum / totalWeight;
    }

    /**
     * Derives the framework-level rollup status from its computed score.
     * {@code IN_PROGRESS} has no automatic derivation condition distinct
     * from these thresholds - it remains a valid contract value a future
     * assessor-driven workflow could set explicitly, but nothing in this
     * module's current data model signals it.
     */
    private ComplianceStatus deriveStatus(int totalControls, double score) {
        if (totalControls == 0) {
            return ComplianceStatus.NOT_ASSESSED;
        }
        if (score >= 90.0) {
            return ComplianceStatus.COMPLIANT;
        }
        if (score >= 50.0) {
            return ComplianceStatus.PARTIAL;
        }
        return ComplianceStatus.NON_COMPLIANT;
    }
}
