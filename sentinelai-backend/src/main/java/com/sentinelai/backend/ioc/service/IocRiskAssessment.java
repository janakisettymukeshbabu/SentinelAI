package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.risk.model.RiskLevel;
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
public class IocRiskAssessment {
    private int riskScore;
    private RiskLevel riskLevel;
    private IocVerdict verdict;

    @Builder.Default
    private List<String> riskFactors = new ArrayList<>();
}
