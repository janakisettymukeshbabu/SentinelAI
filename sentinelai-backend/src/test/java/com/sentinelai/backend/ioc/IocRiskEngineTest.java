package com.sentinelai.backend.ioc;

import com.sentinelai.backend.ioc.model.IocNormalizedEvidence;
import com.sentinelai.backend.ioc.model.IocVerdict;
import com.sentinelai.backend.ioc.service.IocRiskAssessment;
import com.sentinelai.backend.ioc.service.IocRiskEngine;
import com.sentinelai.backend.ioc.service.IocRiskEngineImpl;
import com.sentinelai.backend.risk.model.RiskLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IocRiskEngineTest {

    private IocRiskEngine riskEngine;

    @BeforeEach
    void setUp() {
        riskEngine = new IocRiskEngineImpl();
    }

    @Test
    @DisplayName("Null evidence produces safe/unknown baseline assessment")
    void testNullEvidence() {
        IocRiskAssessment assessment = riskEngine.evaluate(null, "https://example.com");

        assertNotNull(assessment);
        assertEquals(0, assessment.getRiskScore());
        assertEquals(RiskLevel.NEGLIGIBLE, assessment.getRiskLevel());
        assertEquals(IocVerdict.UNKNOWN, assessment.getVerdict());
    }

    @Test
    @DisplayName("High threat evidence with brand impersonation calculates MALICIOUS and CRITICAL risk")
    void testMaliciousBrandImpersonation() {
        IocNormalizedEvidence evidence = IocNormalizedEvidence.builder()
                .maliciousScore(85)
                .categories(List.of("phishing"))
                .tags(List.of("malicious-campaign"))
                .detectedBrands(List.of("Microsoft Office 365"))
                .pageTitle("Sign in to your Microsoft Account")
                .domain("login-microsoft-secure.top")
                .build();

        IocRiskAssessment assessment = riskEngine.evaluate(evidence, "https://login-microsoft-secure.top/signin/password-verify");

        assertNotNull(assessment);
        assertEquals(100, assessment.getRiskScore(), "Score should be capped at 100");
        assertEquals(RiskLevel.CRITICAL, assessment.getRiskLevel());
        assertEquals(IocVerdict.MALICIOUS, assessment.getVerdict());
        assertFalse(assessment.getRiskFactors().isEmpty());
    }

    @Test
    @DisplayName("Suspicious heuristics (raw IP host, keywords) elevate risk to SUSPICIOUS")
    void testSuspiciousHeuristics() {
        IocNormalizedEvidence evidence = IocNormalizedEvidence.builder()
                .maliciousScore(10)
                .domain("198.51.100.45")
                .build();

        IocRiskAssessment assessment = riskEngine.evaluate(evidence, "http://198.51.100.45/account/update-password");

        assertNotNull(assessment);
        assertTrue(assessment.getRiskScore() >= 40, "Should score in suspicious range");
        assertEquals(IocVerdict.SUSPICIOUS, assessment.getVerdict());
        assertTrue(assessment.getRiskFactors().stream().anyMatch(f -> f.contains("IP address")));
    }

    @Test
    @DisplayName("Benign site with verified provider scan produces SAFE verdict with NEGLIGIBLE risk")
    void testSafeDomain() {
        IocNormalizedEvidence evidence = IocNormalizedEvidence.builder()
                .scanId("scan-verified-clean-01")
                .maliciousScore(0)
                .domain("sentinelai.io")
                .httpStatus(200)
                .pageTitle("SentinelAI Documentation")
                .build();

        IocRiskAssessment assessment = riskEngine.evaluate(evidence, "https://sentinelai.io/docs/intro");

        assertNotNull(assessment);
        assertTrue(assessment.getRiskScore() < 20);
        assertEquals(RiskLevel.NEGLIGIBLE, assessment.getRiskLevel());
        assertEquals(IocVerdict.SAFE, assessment.getVerdict());
    }

    @Test
    @DisplayName("Empty or unverified evidence without provider scan produces INCONCLUSIVE verdict")
    void testEmptyEvidenceWithoutProviderVerification() {
        IocNormalizedEvidence evidence = IocNormalizedEvidence.builder()
                .domain("unscanned-domain.com")
                .build();

        IocRiskAssessment assessment = riskEngine.evaluate(evidence, "https://unscanned-domain.com/index.html");

        assertNotNull(assessment);
        assertEquals(0, assessment.getRiskScore());
        assertEquals(IocVerdict.INCONCLUSIVE, assessment.getVerdict());
        assertTrue(assessment.getRiskFactors().stream().anyMatch(f -> f.contains("PROVIDER_UNAVAILABLE")));
    }
}
