package com.sentinelai.backend.reporting.mapper;

import com.sentinelai.backend.reporting.dto.response.ReportResponse;
import com.sentinelai.backend.reporting.dto.response.ReportSummaryDto;
import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.model.ReportSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Maps between the persisted {@link Report} (and its embedded
 * {@link ReportSummary}) and {@link ReportResponse}. Fully self-contained -
 * no external service lookups are needed, since {@code generatedByName} is
 * already denormalized onto the entity at generation time.
 */
@Mapper(componentModel = "spring")
public interface ReportMapper {

    @Mapping(target = "type", expression = "java(report.getType() == null ? null : report.getType().getValue())")
    @Mapping(target = "status", expression = "java(report.getStatus() == null ? null : report.getStatus().getValue())")
    @Mapping(target = "generatedAt", expression = "java(report.getCreatedAt() == null ? null : report.getCreatedAt().toString())")
    ReportResponse toResponse(Report report);

    ReportSummaryDto toSummaryDto(ReportSummary summary);
}
