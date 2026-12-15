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
public class IocAiAnalysis {
    private String threatSummary;
    private String aiAssessment;
    private String aiThreatType;
    private String aiRiskExplanation;

    @Builder.Default
    private List<String> aiIndicators = new ArrayList<>();

    @Builder.Default
    private List<String> phishingIndicators = new ArrayList<>();

    @Builder.Default
    private List<String> solverRecommendations = new ArrayList<>();

    @Builder.Default
    private List<String> aiRecommendedInvestigationActions = new ArrayList<>();

    @Builder.Default
    private List<String> aiRecommendedContainmentActions = new ArrayList<>();

    private Double confidenceScore;
    private String modelUsed;
    private boolean fallbackApplied;
    @Builder.Default
    private boolean aiAvailable = true;
    private String aiErrorMessage;

    public String getAiAssessment() {
        return aiAssessment != null ? aiAssessment : threatSummary;
    }

    public List<String> getAiIndicators() {
        return (aiIndicators != null && !aiIndicators.isEmpty()) ? aiIndicators : phishingIndicators;
    }
}
