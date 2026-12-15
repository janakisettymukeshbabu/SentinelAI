package com.sentinelai.backend.asset.service;

import com.sentinelai.backend.asset.dto.request.CreateAssetRequest;
import com.sentinelai.backend.asset.dto.request.UpdateAssetRequest;
import com.sentinelai.backend.asset.dto.response.AssetDto;
import com.sentinelai.backend.asset.dto.response.AssetStatsDto;
import com.sentinelai.backend.asset.mapper.AssetMapper;
import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.model.AssetRiskLevel;
import com.sentinelai.backend.asset.model.AssetStatus;
import com.sentinelai.backend.asset.model.AssetType;
import com.sentinelai.backend.asset.repository.AssetRepository;
import com.sentinelai.backend.asset.repository.AssetSearchCriteria;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.vulnerability.model.VulnerabilityStatus;
import com.sentinelai.backend.vulnerability.repository.VulnerabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AssetService} implementation.
 *
 * <p>Stats definitions (not specified by the frontend, which only consumes
 * the resolved numbers) are documented per-field below; they're reasonable
 * defaults that can be revisited once a real discovery/scanning pipeline
 * exists.</p>
 */
@Service
@RequiredArgsConstructor
public class AssetServiceImpl implements AssetService {

    private static final EnumSet<AssetRiskLevel> AT_RISK_LEVELS = EnumSet.of(AssetRiskLevel.HIGH, AssetRiskLevel.CRITICAL);

    private final AssetRepository assetRepository;
    private final AssetMapper assetMapper;
    private final VulnerabilityRepository vulnerabilityRepository;

    @Override
    public AssetDto create(CreateAssetRequest request) {
        Asset asset = assetMapper.toEntity(request);
        asset.setLastSeen(Instant.now());
        Asset saved = assetRepository.save(asset);
        return assetMapper.toDto(saved);
    }

    @Override
    public AssetDto getById(String id) {
        return assetMapper.toDto(findActiveOrThrow(id));
    }

    @Override
    public Page<AssetDto> search(AssetSearchCriteria criteria, Pageable pageable) {
        return assetRepository.search(criteria, pageable).map(assetMapper::toDto);
    }

    @Override
    public AssetDto update(String id, UpdateAssetRequest request) {
        Asset asset = findActiveOrThrow(id);
        assetMapper.updateEntityFromRequest(request, asset);
        Asset saved = assetRepository.save(asset);
        return assetMapper.toDto(saved);
    }

    @Override
    public void delete(String id) {
        Asset asset = findActiveOrThrow(id);
        asset.setDeleted(true);
        assetRepository.save(asset);
    }

    @Override
    public AssetStatsDto getStats() {
        long total = assetRepository.countByDeletedFalse();
        long active = assetRepository.countByDeletedFalseAndStatus(AssetStatus.ACTIVE);
        long atRisk = assetRepository.countByDeletedFalseAndCriticalityIn(AT_RISK_LEVELS);
        long critical = assetRepository.countByDeletedFalseAndCriticalityIn(EnumSet.of(AssetRiskLevel.CRITICAL));
        long withVulnerabilities = assetRepository.countByDeletedFalseAndVulnerabilitiesGreaterThan(0);
        long discovered24h = assetRepository.countByDeletedFalseAndCreatedAtAfter(Instant.now().minus(24, ChronoUnit.HOURS));

        Map<AssetType, Long> byTypeRaw = assetRepository.countGroupedByType();
        Map<String, Long> byType = new LinkedHashMap<>();
        for (AssetType type : AssetType.values()) {
            byType.put(type.getValue(), byTypeRaw.getOrDefault(type, 0L));
        }

        return AssetStatsDto.builder()
                .total(total)
                .active(active)
                .atRisk(atRisk)
                .critical(critical)
                .withVulnerabilities(withVulnerabilities)
                .discovered24h(discovered24h)
                .byType(byType)
                .build();
    }

    @Override
    public void updateVulnerabilityCount(String id, int delta) {
        if (id == null || id.isBlank()) return;
        assetRepository.findByIdAndDeletedFalse(id).ifPresent(asset -> {
            int newCount = Math.max(0, asset.getVulnerabilities() + delta);
            asset.setVulnerabilities(newCount);
            assetRepository.save(asset);
        });
    }

    @Override
    @Auditable(action = "ASSET_COUNTERS_RECONCILED", entityType = "Asset")
    public void reconcileCounters() {
        List<Asset> assets = assetRepository.findAllByDeletedFalse();
        for (Asset asset : assets) {
            long count = vulnerabilityRepository.countByDeletedFalseAndPrimaryAssetIdAndStatusIn(
                    asset.getId(),
                    List.of(VulnerabilityStatus.OPEN, VulnerabilityStatus.IN_REMEDIATION)
            );
            asset.setVulnerabilities((int) count);
            assetRepository.save(asset);
        }
    }

    private Asset findActiveOrThrow(String id) {
        return assetRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Asset", id));
    }
}
