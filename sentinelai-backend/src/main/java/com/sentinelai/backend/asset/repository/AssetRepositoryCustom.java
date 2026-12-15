package com.sentinelai.backend.asset.repository;

import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.model.AssetType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface AssetRepositoryCustom {

    /**
     * Filters non-deleted assets by any combination of type/status/criticality
     * (exact match) and a free-text search (case-insensitive match against
     * name, hostname, or IP address), then paginates/sorts the result.
     */
    Page<Asset> search(AssetSearchCriteria criteria, Pageable pageable);

    /** Count of non-deleted assets grouped by {@link AssetType}. */
    Map<AssetType, Long> countGroupedByType();
}

