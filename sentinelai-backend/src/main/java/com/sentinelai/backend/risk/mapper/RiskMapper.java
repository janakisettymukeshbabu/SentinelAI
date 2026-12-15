package com.sentinelai.backend.risk.mapper;

import com.sentinelai.backend.risk.dto.request.CreateRiskRequest;
import com.sentinelai.backend.risk.dto.request.RiskPredictionRequest;
import com.sentinelai.backend.risk.dto.request.RiskTreatmentRequest;
import com.sentinelai.backend.risk.dto.request.UpdateRiskRequest;
import com.sentinelai.backend.risk.dto.response.RiskPredictionDto;
import com.sentinelai.backend.risk.dto.response.RiskResponse;
import com.sentinelai.backend.risk.dto.response.RiskTreatmentDto;
import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskPrediction;
import com.sentinelai.backend.risk.model.RiskTreatment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Maps between the persisted {@link Risk} (and its embedded documents) and
 * the frontend-facing DTOs, translating enum fields to/from the lowercase
 * wire strings the frontend expects. Fully self-contained, like
 * {@code VulnerabilityMapper} - no external service lookups are needed since
 * {@code owner}/treatment {@code owner} are plain passthrough strings.
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface RiskMapper {

    // ---------------------------------------------------------------
    // Entity -> DTO
    // ---------------------------------------------------------------

    @Mapping(target = "category", expression = "java(risk.getCategory() == null ? null : risk.getCategory().getValue())")
    @Mapping(target = "status", expression = "java(risk.getStatus() == null ? null : risk.getStatus().getValue())")
    @Mapping(target = "level", expression = "java(risk.getLevel() == null ? null : risk.getLevel().getValue())")
    @Mapping(target = "identifiedAt", expression = "java(risk.getCreatedAt() == null ? null : risk.getCreatedAt().toString())")
    @Mapping(target = "updatedAt", expression = "java(risk.getUpdatedAt() == null ? null : risk.getUpdatedAt().toString())")
    @Mapping(target = "reviewDate", expression = "java(risk.getReviewDate() == null ? null : risk.getReviewDate().toString())")
    @Mapping(target = "treatments", source = "treatments")
    @Mapping(target = "aiPrediction", source = "aiPrediction")
    RiskResponse toResponse(Risk risk);

    @Mapping(target = "type", expression = "java(treatment.getType() == null ? null : treatment.getType().getValue())")
    @Mapping(target = "status", expression = "java(treatment.getStatus() == null ? null : treatment.getStatus().getValue())")
    @Mapping(target = "targetDate", expression = "java(treatment.getTargetDate() == null ? null : treatment.getTargetDate().toString())")
    RiskTreatmentDto toTreatmentDto(RiskTreatment treatment);

    @Mapping(target = "predictedLevel", expression = "java(prediction.getPredictedLevel() == null ? null : prediction.getPredictedLevel().getValue())")
    RiskPredictionDto toPredictionDto(RiskPrediction prediction);

    // ---------------------------------------------------------------
    // CreateRiskRequest -> new Risk
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "riskScore", ignore = true)
    @Mapping(target = "category", expression = "java(com.sentinelai.backend.risk.model.RiskCategory.fromValue(request.getCategory()))")
    @Mapping(target = "level", expression = "java(request.getLevel() != null ? com.sentinelai.backend.risk.model.RiskLevel.fromValue(request.getLevel()) : null)")
    @Mapping(target = "treatments", source = "treatments")
    @Mapping(target = "aiPrediction", source = "aiPrediction")
    Risk toEntity(CreateRiskRequest request);

    @Mapping(target = "type", expression = "java(com.sentinelai.backend.risk.model.TreatmentType.fromValue(request.getType()))")
    @Mapping(target = "status", expression = "java(com.sentinelai.backend.risk.model.TreatmentStatus.fromValue(request.getStatus()))")
    RiskTreatment toTreatmentEntity(RiskTreatmentRequest request);

    @Mapping(target = "predictedLevel", expression = "java(com.sentinelai.backend.risk.model.RiskLevel.fromValue(request.getPredictedLevel()))")
    RiskPrediction toPredictionEntity(RiskPredictionRequest request);

    // ---------------------------------------------------------------
    // UpdateRiskRequest -> existing Risk (partial update)
    // ---------------------------------------------------------------

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "riskScore", ignore = true)
    @Mapping(target = "likelihood", expression = "java(request.getLikelihood() != null ? request.getLikelihood() : risk.getLikelihood())")
    @Mapping(target = "impact", expression = "java(request.getImpact() != null ? request.getImpact() : risk.getImpact())")
    @Mapping(target = "category", expression = "java(request.getCategory() != null ? com.sentinelai.backend.risk.model.RiskCategory.fromValue(request.getCategory()) : risk.getCategory())")
    @Mapping(target = "level", expression = "java(request.getLevel() != null ? com.sentinelai.backend.risk.model.RiskLevel.fromValue(request.getLevel()) : risk.getLevel())")
    @Mapping(target = "treatments", expression = "java(request.getTreatments() != null ? toTreatmentEntityList(request.getTreatments()) : risk.getTreatments())")
    @Mapping(target = "aiPrediction", expression = "java(request.getAiPrediction() != null ? toPredictionEntity(request.getAiPrediction()) : risk.getAiPrediction())")
    void updateEntityFromRequest(UpdateRiskRequest request, @MappingTarget Risk risk);

    java.util.List<RiskTreatment> toTreatmentEntityList(java.util.List<RiskTreatmentRequest> requests);
}
