package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Encapsulates threat intelligence scan outcome and normalized in-memory evidence from the provider.
 * Provider-neutral DTO containing fields reliably derived from scanning without inventing synthetic data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThreatIntelligenceResult {

    private String provider;
    private String scanId;
    private String submittedUrl;
    private String pageTitle;
    private String finalUrl;
    private Integer redirectCount;

    @Builder.Default
    private List<String> contactedDomains = new ArrayList<>();

    @Builder.Default
    private List<String> contactedIps = new ArrayList<>();

    private Integer httpStatus;
    private boolean screenshotAvailable;
    private String screenshotUrl;
    private String reportUrl;

    /**
     * Detailed normalized security evidence, including ASN, TLS issuer, and engine verdicts.
     */
    private IocNormalizedEvidence evidence;

    @Builder.Default
    private boolean successful = true;

    private String errorMessage;
}
