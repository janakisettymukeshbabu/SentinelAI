package com.sentinelai.backend.asset.service;

import com.sentinelai.backend.asset.dto.request.CreateAssetRequest;
import com.sentinelai.backend.asset.dto.request.UpdateAssetRequest;
import com.sentinelai.backend.asset.dto.response.AssetDto;
import com.sentinelai.backend.asset.dto.response.AssetStatsDto;
import com.sentinelai.backend.asset.repository.AssetSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AssetService {

    AssetDto create(CreateAssetRequest request);

    AssetDto getById(String id);

    Page<AssetDto> search(AssetSearchCriteria criteria, Pageable pageable);

    AssetDto update(String id, UpdateAssetRequest request);

    void delete(String id);

    AssetStatsDto getStats();
    
    void updateVulnerabilityCount(String id, int delta);

    void reconcileCounters();
}
