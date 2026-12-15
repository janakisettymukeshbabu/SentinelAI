package com.sentinelai.backend.ioc.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IocNormalizedEvidence {
    private String iocType;
    private String submittedUrl;
    private String scanId;
    private String domain;
    private String finalUrl;
    private Integer redirectCount;
    private String ipAddress;
    private String ipCountry;
    private String country;
    private String asn;
    private String asnName;
    private String server;
    private String pageTitle;
    private String tlsIssuer;
    private String tlsInformation;
    private Integer httpStatus;
    private Integer maliciousScore;
    private Boolean screenshotAvailable;
    private String scanStatus;

    @Builder.Default
    private List<String> contactedDomains = new ArrayList<>();

    @Builder.Default
    private List<String> contactedIps = new ArrayList<>();

    @Builder.Default
    private List<String> providerVerdicts = new ArrayList<>();

    @Builder.Default
    private List<String> engineVerdicts = new ArrayList<>();

    @Builder.Default
    private List<String> communityVerdicts = new ArrayList<>();

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private List<String> categories = new ArrayList<>();

    @Builder.Default
    private List<String> detectedBrands = new ArrayList<>();
}
