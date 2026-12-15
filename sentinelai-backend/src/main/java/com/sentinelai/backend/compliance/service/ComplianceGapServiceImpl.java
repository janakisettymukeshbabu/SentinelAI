package com.sentinelai.backend.compliance.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.compliance.dto.request.CreateGapRequest;
import com.sentinelai.backend.compliance.dto.request.GapFilterRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapRequest;
import com.sentinelai.backend.compliance.dto.request.UpdateGapStatusRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceGapResponse;
import com.sentinelai.backend.compliance.mapper.ComplianceGapMapper;
import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.model.GapStatus;
import com.sentinelai.backend.compliance.repository.ComplianceControlRepository;
import com.sentinelai.backend.compliance.repository.ComplianceGapRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Default {@link ComplianceGapService} implementation.
 *
 * <p>Keeps {@code ComplianceControl.gaps} (a plain {@code List<String>} of
 * gap titles, per the frontend contract) in sync with this gap's lifecycle:
 * appended on creation, removed once the gap is resolved or deleted - the
 * "integration with existing modules" this module's own
 * {@code ComplianceControl}/{@code ComplianceGap} entities document. Both
 * repositories belong to this same module, so this is an intra-module
 * dependency, not a cross-module one.</p>
 *
 * <p><strong>Audit:</strong> mutating methods are annotated with
 * {@code @Auditable}, same convention as every other business module.</p>
 */
@Service
@RequiredArgsConstructor
public class ComplianceGapServiceImpl implements ComplianceGapService {

    private static final String SEQUENCE_NAME = "compliance_gap_seq";
    private static final String ID_PREFIX = "GAP";

    private final ComplianceGapRepository gapRepository;
    private final ComplianceControlRepository controlRepository;
    private final ComplianceGapMapper gapMapper;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Override
    @Auditable(action = "COMPLIANCE_GAP_CREATED", entityType = "ComplianceGap")
    public ComplianceGapResponse create(CreateGapRequest request) {
        ComplianceGap gap = gapMapper.toEntity(request);
        gap.setId(sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX));
        gap.setStatus(GapStatus.OPEN);

        ComplianceGap saved = gapRepository.save(gap);
        linkGapToControl(saved);

        return gapMapper.toResponse(saved);
    }

    @Override
    public ComplianceGapResponse getById(String id) {
        return gapMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<ComplianceGapResponse> search(GapFilterRequest filter, Pageable pageable) {
        ComplianceFramework framework = parseFrameworkOrNull(filter.getFramework());
        GapSeverity severity = parseSeverityOrNull(filter.getSeverity());
        GapStatus status = parseStatusOrNull(filter.getStatus());
        String controlId = GapFilterRequest.isBlankOrAll(filter.getControlId()) ? null : filter.getControlId();
        String search = GapFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<ComplianceGap> page = gapRepository.search(framework, severity, status, controlId, search, pageable);
        return page.map(gapMapper::toResponse);
    }

    @Override
    @Auditable(action = "COMPLIANCE_GAP_UPDATED", entityType = "ComplianceGap")
    public ComplianceGapResponse update(String id, UpdateGapRequest request) {
        ComplianceGap gap = findActiveOrThrow(id);
        String previousControlId = gap.getControlId();
        String previousTitle = gap.getTitle();

        gapMapper.updateEntityFromRequest(request, gap);
        ComplianceGap saved = gapRepository.save(gap);

        boolean controlChanged = request.getControlId() != null && !request.getControlId().equals(previousControlId);
        boolean titleChanged = request.getTitle() != null && !request.getTitle().equals(previousTitle);

        if (controlChanged) {
            unlinkGapFromControlByTitle(previousControlId, previousTitle);
            linkGapToControl(saved);
        } else if (titleChanged) {
            unlinkGapFromControlByTitle(previousControlId, previousTitle);
            linkGapToControl(saved);
        }

        return gapMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "COMPLIANCE_GAP_DELETED", entityType = "ComplianceGap")
    public void delete(String id) {
        ComplianceGap gap = findActiveOrThrow(id);
        gap.setDeleted(true);
        gapRepository.save(gap);
        unlinkGapFromControlByTitle(gap.getControlId(), gap.getTitle());
    }

    @Override
    @Auditable(action = "COMPLIANCE_GAP_STATUS_CHANGED", entityType = "ComplianceGap")
    public ComplianceGapResponse updateStatus(String id, UpdateGapStatusRequest request) {
        ComplianceGap gap = findActiveOrThrow(id);
        GapStatus newStatus = GapStatus.fromValue(request.getStatus());
        gap.setStatus(newStatus);

        ComplianceGap saved = gapRepository.save(gap);

        if (newStatus == GapStatus.RESOLVED) {
            unlinkGapFromControlByTitle(saved.getControlId(), saved.getTitle());
        } else {
            linkGapToControl(saved);
        }

        return gapMapper.toResponse(saved);
    }

    // --- helpers ---

    private ComplianceGap findActiveOrThrow(String id) {
        return gapRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("ComplianceGap", id));
    }

    private void linkGapToControl(ComplianceGap gap) {
        if (gap.getControlId() == null) {
            return;
        }
        controlRepository.findByIdAndDeletedFalse(gap.getControlId())
                .or(() -> controlRepository.findByControlIdAndDeletedFalse(gap.getControlId()))
                .ifPresent(control -> {
                    if (control.getGaps() == null) {
                        control.setGaps(new java.util.ArrayList<>());
                    }
                    if (!control.getGaps().contains(gap.getTitle())) {
                        control.getGaps().add(gap.getTitle());
                        controlRepository.save(control);
                    }
                });
    }

    private void unlinkGapFromControlByTitle(String controlId, String title) {
        if (controlId == null || title == null) {
            return;
        }
        controlRepository.findByIdAndDeletedFalse(controlId)
                .or(() -> controlRepository.findByControlIdAndDeletedFalse(controlId))
                .ifPresent(control -> {
                    if (control.getGaps() != null && control.getGaps().remove(title)) {
                        controlRepository.save(control);
                    }
                });
    }

    private ComplianceFramework parseFrameworkOrNull(String value) {
        if (GapFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return ComplianceFramework.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid framework: " + value);
        }
    }

    private GapSeverity parseSeverityOrNull(String value) {
        if (GapFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return GapSeverity.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid severity: " + value);
        }
    }

    private GapStatus parseStatusOrNull(String value) {
        if (GapFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return GapStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }
}
