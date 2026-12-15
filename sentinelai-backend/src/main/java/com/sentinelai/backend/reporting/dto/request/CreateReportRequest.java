package com.sentinelai.backend.reporting.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.reporting.model.ReportType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * Note: {@code status}/{@code pages}/{@code summary} are never client-set -
 * generation is synchronous and fully server-computed (see
 * {@code ReportServiceImpl.generate}).
 */
@Getter
@Setter
@Schema(name = "CreateReportRequest")
public class CreateReportRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Type is required")
    @ValidEnum(enumClass = ReportType.class, caseSensitive = false, message = "Invalid report type")
    private String type;

    @NotBlank(message = "Period label is required")
    private String periodLabel;
}
