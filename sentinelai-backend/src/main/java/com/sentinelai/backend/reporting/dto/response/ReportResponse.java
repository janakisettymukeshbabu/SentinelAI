package com.sentinelai.backend.reporting.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "Report")
public class ReportResponse {

    private String id;
    private String title;
    private String type;
    private String status;
    private int pages;
    private String generatedByName;
    private String periodLabel;
    private String generatedAt;
    private ReportSummaryDto summary;
    private String failureReason;
}
