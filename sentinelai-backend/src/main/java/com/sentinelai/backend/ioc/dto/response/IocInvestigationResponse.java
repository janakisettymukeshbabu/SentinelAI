package com.sentinelai.backend.ioc.dto.response;

import com.sentinelai.backend.ioc.model.IocAiAnalysis;
import com.sentinelai.backend.ioc.model.IocInvestigationStatus;
import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import com.sentinelai.backend.ioc.model.IocType;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.risk.model.RiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IocInvestigationResponse {

    private String investigationId;
    private String incidentId;
    private String submittedByUserId;
    private String investigatorUserId;
    private IocType iocType;
    private String iocValue;
    private String normalizedIocValue;
    private String provider;
    private String providerScanId;
    private IocInvestigationStatus status;
    private IocVerdict verdict;
    private RiskLevel riskLevel;
    private Integer riskScore;

    @Builder.Default
    private List<String> riskFactors = new ArrayList<>();

    private String urlscanUuid;
    private String urlscanReportUrl;
    private String urlscanScreenshotUrl;
    private IocNormalizedEvidence normalizedEvidence;
    private IocAiAnalysis aiAnalysis;
    private String solverNotes;
    private String errorMessage;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant submittedAt;
    private Instant completedAt;
}
