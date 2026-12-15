package com.sentinelai.backend.soc.service;

import com.sentinelai.backend.soc.dto.request.CreateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.SecurityEventFilterRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventRequest;
import com.sentinelai.backend.soc.dto.request.UpdateSecurityEventStatusRequest;
import com.sentinelai.backend.soc.dto.response.EventVolumePointResponse;
import com.sentinelai.backend.soc.dto.response.SecurityEventResponse;
import com.sentinelai.backend.soc.dto.response.SocStatisticsResponse;
import com.sentinelai.backend.soc.dto.response.ThreatTypeCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SecurityEventService {

    SecurityEventResponse create(CreateSecurityEventRequest request);

    SecurityEventResponse getById(String id);

    Page<SecurityEventResponse> search(SecurityEventFilterRequest filter, Pageable pageable);

    SecurityEventResponse update(String id, UpdateSecurityEventRequest request);

    void delete(String id);

    SecurityEventResponse updateStatus(String id, UpdateSecurityEventStatusRequest request);

    SocStatisticsResponse getStats();

    List<EventVolumePointResponse> getEventVolume();

    List<ThreatTypeCountResponse> getTopThreatTypes();

    com.sentinelai.backend.soc.dto.response.UnifiedSocOverviewResponse getUnifiedOverview();
}

