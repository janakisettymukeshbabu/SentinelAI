package com.sentinelai.backend.ioc.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import com.sentinelai.backend.risk.model.RiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Persisted IOC Investigation document.
 * Tracks security scanning, normalized threat evidence, deterministic risk scoring,
 * and AI interpretation for suspicious URLs/IOCs attached to an Incident.
 */
@Document(collection = "ioc_investigations")
@CompoundIndexes({
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}"),
        @CompoundIndex(name = "incident_ioc_idx", def = "{'incidentId': 1, 'iocValue': 1}")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IocInvestigation extends BaseEntity {

    @Indexed(unique = true)
    private String investigationId;

    @Indexed
    private String incidentId;

    @Indexed
    private String submittedByUserId;

    private IocType iocType;

    private String iocValue;

    private String normalizedIocValue;

    @Indexed
    @Builder.Default
    private IocInvestigationStatus status = IocInvestigationStatus.PENDING;

    @Builder.Default
    private IocVerdict verdict = IocVerdict.UNKNOWN;

    private RiskLevel riskLevel;

    private Integer riskScore;

    @Builder.Default
    private List<String> riskFactors = new ArrayList<>();

    private String provider;

    @Indexed
    private String providerScanId;

    private String urlscanUuid;

    private String urlscanReportUrl;

    private String urlscanScreenshotUrl;

    private IocNormalizedEvidence normalizedEvidence;

    private IocAiAnalysis aiAnalysis;

    private String solverNotes;

    private String errorMessage;

    private Instant submittedAt;

    private Instant completedAt;

    /**
     * Alias getter for {@link #submittedByUserId} for audit specification compatibility.
     */
    public String getInvestigatorUserId() {
        return submittedByUserId;
    }

    public void setInvestigatorUserId(String investigatorUserId) {
        this.submittedByUserId = investigatorUserId;
    }
}
