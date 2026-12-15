package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.dto.request.CreateIocInvestigationRequest;
import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;

import java.util.List;

public interface IocInvestigationService {

    /**
     * Initiates and runs an IOC investigation for an incident.
     * Enforces solver authorization, URL validation, threat scanning,
     * deterministic risk scoring, and AI threat interpretation.
     *
     * @param request creation request
     * @param actorId authenticated caller user ID
     * @return investigation response
     */
    IocInvestigationResponse createInvestigation(CreateIocInvestigationRequest request, String actorId);

    /**
     * Retrieves an investigation by its investigation ID or document ID.
     *
     * @param id investigation ID or Mongo ID
     * @param actorId authenticated caller user ID
     * @return investigation response
     */
    IocInvestigationResponse getInvestigationById(String id, String actorId);

    /**
     * Lists all investigations associated with a given incident.
     *
     * @param incidentId incident ID
     * @param actorId authenticated caller user ID
     * @return list of investigations ordered by creation date descending
     */
    List<IocInvestigationResponse> getInvestigationsByIncidentId(String incidentId, String actorId);
}
