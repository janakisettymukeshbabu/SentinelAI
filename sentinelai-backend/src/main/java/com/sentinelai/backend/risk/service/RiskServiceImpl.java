package com.sentinelai.backend.risk.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.risk.dto.request.CreateRiskRequest;
import com.sentinelai.backend.risk.dto.request.RiskFilterRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskStatusRequest;
import com.sentinelai.backend.risk.dto.response.RiskMatrixCellResponse;
import com.sentinelai.backend.risk.dto.response.RiskResponse;
import com.sentinelai.backend.risk.dto.response.RiskStatisticsResponse;
import com.sentinelai.backend.risk.mapper.RiskMapper;
import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.model.RiskStatus;
import com.sentinelai.backend.risk.repository.RiskRepository;
import com.sentinelai.backend.risk.repository.RiskRepositoryCustom.RiskMatrixRow;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link RiskService} implementation.
 *
 * <p><strong>Audit:</strong> mutating methods are annotated with
 * {@code @Auditable} - the Module 0 marker, inert until the future Audit &amp;
 * Governance module adds an interceptor, same convention as every other
 * business module so far.</p>
 */
@Service
@RequiredArgsConstructor
public class RiskServiceImpl implements RiskService {

    private static final String SEQUENCE_NAME = "risk_seq";
    private static final String ID_PREFIX = "RSK";

    private final RiskRepository riskRepository;
    private final RiskMapper riskMapper;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Override
    @Auditable(action = "RISK_CREATED", entityType = "Risk")
    public RiskResponse create(CreateRiskRequest request) {
        Risk risk = riskMapper.toEntity(request);
        risk.setId(sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX));
        risk.setStatus(RiskStatus.IDENTIFIED);
        risk.setRiskScore(computeRiskScore(request.getLikelihood(), request.getImpact()));
        if (risk.getLevel() == null) {
            risk.setLevel(levelForScore(risk.getRiskScore()));
        }

        Risk saved = riskRepository.save(risk);
        return riskMapper.toResponse(saved);
    }

    @Override
    public RiskResponse getById(String id) {
        return riskMapper.toResponse(findActiveOrThrow(id));
    }

    @Override
    public Page<RiskResponse> search(RiskFilterRequest filter, Pageable pageable) {
        RiskCategory category = parseCategoryOrNull(filter.getCategory());
        RiskStatus status = parseStatusOrNull(filter.getStatus());
        RiskLevel level = parseLevelOrNull(filter.getLevel());
        String owner = RiskFilterRequest.isBlankOrAll(filter.getOwner()) ? null : filter.getOwner();
        String affectedAsset = RiskFilterRequest.isBlankOrAll(filter.getAffectedAsset()) ? null : filter.getAffectedAsset();
        String search = RiskFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        Page<Risk> page = riskRepository.search(category, status, level, owner, affectedAsset, search, pageable);
        return page.map(riskMapper::toResponse);
    }

    @Override
    @Auditable(action = "RISK_UPDATED", entityType = "Risk")
    public RiskResponse update(String id, UpdateRiskRequest request) {
        Risk risk = findActiveOrThrow(id);
        boolean scoreInputsChanged = request.getLikelihood() != null || request.getImpact() != null;

        riskMapper.updateEntityFromRequest(request, risk);

        if (scoreInputsChanged) {
            risk.setRiskScore(computeRiskScore(risk.getLikelihood(), risk.getImpact()));
            if (request.getLevel() == null) {
                risk.setLevel(levelForScore(risk.getRiskScore()));
            }
        }

        Risk saved = riskRepository.save(risk);
        return riskMapper.toResponse(saved);
    }

    @Override
    @Auditable(action = "RISK_DELETED", entityType = "Risk")
    public void delete(String id) {
        Risk risk = findActiveOrThrow(id);
        risk.setDeleted(true);
        riskRepository.save(risk);
    }

    @Override
    @Auditable(action = "RISK_STATUS_CHANGED", entityType = "Risk")
    public RiskResponse updateStatus(String id, UpdateRiskStatusRequest request) {
        Risk risk = findActiveOrThrow(id);
        risk.setStatus(RiskStatus.fromValue(request.getStatus()));

        Risk saved = riskRepository.save(risk);
        return riskMapper.toResponse(saved);
    }

    @Override
    public RiskStatisticsResponse getStats() {
        long total = riskRepository.countByDeletedFalse();
        long critical = riskRepository.countByDeletedFalseAndLevel(RiskLevel.CRITICAL);
        long high = riskRepository.countByDeletedFalseAndLevel(RiskLevel.HIGH);
        long medium = riskRepository.countByDeletedFalseAndLevel(RiskLevel.MEDIUM);
        long low = riskRepository.countByDeletedFalseAndLevel(RiskLevel.LOW);
        long treated = riskRepository.countByDeletedFalseAndStatus(RiskStatus.TREATING);
        long accepted = riskRepository.countByDeletedFalseAndStatus(RiskStatus.ACCEPTED);
        double avgRiskScore = riskRepository.averageRiskScore();

        return RiskStatisticsResponse.builder()
                .total(total)
                .critical(critical)
                .high(high)
                .medium(medium)
                .low(low)
                .treated(treated)
                .accepted(accepted)
                .avgRiskScore(avgRiskScore)
                .build();
    }

    @Override
    public List<RiskMatrixCellResponse> getMatrix() {
        List<RiskMatrixRow> rows = riskRepository.findMatrixRows();

        Map<String, List<RiskMatrixRow>> byCell = new LinkedHashMap<>();
        for (RiskMatrixRow row : rows) {
            String key = row.likelihood() + ":" + row.impact();
            byCell.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        List<RiskMatrixCellResponse> cells = new ArrayList<>();
        for (Map.Entry<String, List<RiskMatrixRow>> entry : byCell.entrySet()) {
            List<RiskMatrixRow> cellRows = entry.getValue();
            RiskMatrixRow first = cellRows.get(0);

            cells.add(RiskMatrixCellResponse.builder()
                    .likelihood(first.likelihood())
                    .impact(first.impact())
                    .count(cellRows.size())
                    .level(dominantLevel(cellRows).getValue())
                    .risks(cellRows.stream().map(RiskMatrixRow::riskId).toList())
                    .build());
        }
        return cells;
    }

    // --- helpers ---

    private Risk findActiveOrThrow(String id) {
        return riskRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Risk", id));
    }

    /** Standard 5x5 risk-matrix formula: likelihood (1-5) x impact (1-5) = score (1-25). */
    private double computeRiskScore(int likelihood, int impact) {
        return (double) likelihood * impact;
    }

    /** Standard 5x5 risk-matrix thresholds over the 1-25 score range. */
    private RiskLevel levelForScore(double score) {
        if (score >= 20) {
            return RiskLevel.CRITICAL;
        } else if (score >= 12) {
            return RiskLevel.HIGH;
        } else if (score >= 6) {
            return RiskLevel.MEDIUM;
        } else if (score >= 3) {
            return RiskLevel.LOW;
        }
        return RiskLevel.NEGLIGIBLE;
    }

    private RiskLevel dominantLevel(List<RiskMatrixRow> cellRows) {
        Map<RiskLevel, Long> counts = new LinkedHashMap<>();
        for (RiskMatrixRow row : cellRows) {
            RiskLevel level = row.level() != null ? row.level() : levelForScore(computeRiskScore(row.likelihood(), row.impact()));
            counts.merge(level, 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(RiskLevel.MEDIUM);
    }

    private RiskCategory parseCategoryOrNull(String value) {
        if (RiskFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return RiskCategory.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid category: " + value);
        }
    }

    private RiskStatus parseStatusOrNull(String value) {
        if (RiskFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return RiskStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }

    private RiskLevel parseLevelOrNull(String value) {
        if (RiskFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return RiskLevel.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid level: " + value);
        }
    }
}
