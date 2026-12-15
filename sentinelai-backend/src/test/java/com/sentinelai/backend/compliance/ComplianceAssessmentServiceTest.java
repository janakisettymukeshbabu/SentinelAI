package com.sentinelai.backend.compliance;

import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.compliance.dto.request.CreateAssessmentRequest;
import com.sentinelai.backend.compliance.dto.response.ComplianceAssessmentResponse;
import com.sentinelai.backend.compliance.model.ComplianceAssessment;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceStatus;
import com.sentinelai.backend.compliance.repository.ComplianceAssessmentRepository;
import com.sentinelai.backend.compliance.repository.ComplianceFrameworkAuditRepository;
import com.sentinelai.backend.compliance.service.ComplianceAssessmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplianceAssessmentServiceTest {

    @Mock
    private ComplianceAssessmentRepository assessmentRepository;

    @Mock
    private ComplianceFrameworkAuditRepository frameworkAuditRepository;

    @InjectMocks
    private ComplianceAssessmentServiceImpl assessmentService;

    private CreateAssessmentRequest request;

    @BeforeEach
    void setUp() {
        request = new CreateAssessmentRequest();
        request.setName("2026 ISO27001 Annual Assessment");
        request.setFramework("iso27001");
        request.setDescription("Comprehensive ISMS audit");
        request.setLeadAssessor("Jane Assessor");
        request.setTargetDate(Instant.parse("2026-12-01T00:00:00Z"));
    }

    @Test
    void create_validRequest_persistsAndReturnsResponse() {
        ComplianceAssessment savedEntity = ComplianceAssessment.builder()
                .name(request.getName())
                .framework(ComplianceFramework.ISO27001)
                .description(request.getDescription())
                .leadAssessor(request.getLeadAssessor())
                .status(ComplianceStatus.IN_PROGRESS)
                .targetDate(request.getTargetDate())
                .build();
        savedEntity.setId("assessment-123");
        savedEntity.setCreatedAt(Instant.now());

        when(assessmentRepository.save(any(ComplianceAssessment.class))).thenReturn(savedEntity);
        when(frameworkAuditRepository.findById("ISO27001")).thenReturn(Optional.empty());

        ComplianceAssessmentResponse response = assessmentService.create(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("assessment-123");
        assertThat(response.getName()).isEqualTo("2026 ISO27001 Annual Assessment");
        assertThat(response.getFramework()).isEqualTo("ISO27001");
        assertThat(response.getFrameworkDisplayName()).isEqualTo("ISO 27001");
        assertThat(response.getStatus()).isEqualTo("in_progress");
        assertThat(response.getLeadAssessor()).isEqualTo("Jane Assessor");

        verify(assessmentRepository).save(any(ComplianceAssessment.class));
        verify(frameworkAuditRepository).save(any());
    }

    @Test
    void getAll_withNullFramework_returnsAllActive() {
        ComplianceAssessment a1 = ComplianceAssessment.builder()
                .name("SOC2 Readiness")
                .framework(ComplianceFramework.SOC2)
                .status(ComplianceStatus.IN_PROGRESS)
                .build();
        a1.setId("a1");

        when(assessmentRepository.findAllByDeletedFalseOrderByCreatedAtDesc()).thenReturn(List.of(a1));

        List<ComplianceAssessmentResponse> list = assessmentService.getAll(null);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getName()).isEqualTo("SOC2 Readiness");
        assertThat(list.get(0).getFrameworkDisplayName()).isEqualTo("SOC 2");
    }

    @Test
    void getById_existingId_returnsResponse() {
        ComplianceAssessment a1 = ComplianceAssessment.builder()
                .name("NIST Evaluation")
                .framework(ComplianceFramework.NIST)
                .status(ComplianceStatus.IN_PROGRESS)
                .build();
        a1.setId("nist-1");

        when(assessmentRepository.findById("nist-1")).thenReturn(Optional.of(a1));

        ComplianceAssessmentResponse response = assessmentService.getById("nist-1");

        assertThat(response.getId()).isEqualTo("nist-1");
        assertThat(response.getFrameworkDisplayName()).isEqualTo("NIST CSF");
    }

    @Test
    void getById_nonExistingId_throwsResourceNotFoundException() {
        when(assessmentRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> assessmentService.getById("missing"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missing");
    }
}
