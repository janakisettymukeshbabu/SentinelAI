package com.sentinelai.backend.asset.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.model.AssetRiskLevel;
import com.sentinelai.backend.asset.model.AssetStatus;

import java.time.Instant;
import java.util.Collection;

/**
 * Standard CRUD/soft-delete finders come from {@link BaseRepository}
 * (Module 0); filtered/paginated search and stats aggregation come from
 * {@link AssetRepositoryCustom}, implemented in {@link AssetRepositoryImpl}.
 * The simple counts below are plain Spring Data derived queries - no custom
 * implementation needed.
 */
public interface AssetRepository extends BaseRepository<Asset>, AssetRepositoryCustom {

    long countByDeletedFalseAndStatus(AssetStatus status);

    long countByDeletedFalseAndCriticalityIn(Collection<AssetRiskLevel> levels);

    long countByDeletedFalseAndVulnerabilitiesGreaterThan(int threshold);

    long countByDeletedFalseAndCreatedAtAfter(Instant instant);
}

