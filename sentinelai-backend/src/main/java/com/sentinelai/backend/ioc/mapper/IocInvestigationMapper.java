package com.sentinelai.backend.ioc.mapper;

import com.sentinelai.backend.ioc.dto.response.IocInvestigationResponse;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class IocInvestigationMapper {

    public IocInvestigationResponse toResponse(IocInvestigation entity) {
        if (entity == null) {
            return null;
        }

        return IocInvestigationResponse.builder()
                .investigationId(entity.getInvestigationId())
                .incidentId(entity.getIncidentId())
                .submittedByUserId(entity.getSubmittedByUserId())
                .investigatorUserId(entity.getSubmittedByUserId())
                .iocType(entity.getIocType())
                .iocValue(entity.getIocValue())
                .normalizedIocValue(entity.getNormalizedIocValue() != null ? entity.getNormalizedIocValue() : entity.getIocValue())
                .provider(entity.getProvider() != null ? entity.getProvider() : "urlscan.io")
                .providerScanId(entity.getProviderScanId() != null ? entity.getProviderScanId() : entity.getUrlscanUuid())
                .status(entity.getStatus())
                .verdict(entity.getVerdict())
                .riskLevel(entity.getRiskLevel())
                .riskScore(entity.getRiskScore())
                .riskFactors(entity.getRiskFactors() != null ? entity.getRiskFactors() : Collections.emptyList())
                .urlscanUuid(entity.getUrlscanUuid())
                .urlscanReportUrl(entity.getUrlscanReportUrl())
                .urlscanScreenshotUrl(entity.getUrlscanScreenshotUrl())
                .normalizedEvidence(entity.getNormalizedEvidence())
                .aiAnalysis(entity.getAiAnalysis())
                .solverNotes(entity.getSolverNotes())
                .errorMessage(entity.getErrorMessage())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .submittedAt(entity.getSubmittedAt())
                .completedAt(entity.getCompletedAt())
                .build();
    }

    public List<IocInvestigationResponse> toResponseList(List<IocInvestigation> entities) {
        if (entities == null) {
            return Collections.emptyList();
        }
        return entities.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
}
