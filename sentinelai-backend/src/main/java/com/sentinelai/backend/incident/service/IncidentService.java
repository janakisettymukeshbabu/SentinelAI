package com.sentinelai.backend.incident.service;

import com.sentinelai.backend.incident.dto.request.AddIncidentNoteRequest;
import com.sentinelai.backend.incident.dto.request.AssignIncidentRequest;
import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.IncidentFilterRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentStatusRequest;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.dto.response.IncidentStatisticsResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IncidentService {

    IncidentResponse create(CreateIncidentRequest request, String reporterId);

    IncidentResponse getById(String id, String actorId);

    Page<IncidentResponse> search(IncidentFilterRequest filter, Pageable pageable, String actorId);

    IncidentResponse update(String id, UpdateIncidentRequest request, String actorId);

    void delete(String id, String actorId);

    IncidentResponse updateStatus(String id, UpdateIncidentStatusRequest request, String actorId);

    IncidentResponse assign(String id, AssignIncidentRequest request, String actorId);

    IncidentResponse addNote(String id, AddIncidentNoteRequest request, String actorId);

    IncidentStatisticsResponse getStats();
}
