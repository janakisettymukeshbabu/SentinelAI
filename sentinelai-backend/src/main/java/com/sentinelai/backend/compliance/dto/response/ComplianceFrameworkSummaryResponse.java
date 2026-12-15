package com.sentinelai.backend.compliance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code ComplianceFrameworkSummary} exactly (see
 * {@code src/types/compliance.types.ts}). Entirely computed at read time by
 * {@code ComplianceFrameworkServiceImpl} from {@code ComplianceControl}
 * documents plus static {@code FrameworkDisplay} metadata and the settable
 * {@code ComplianceFrameworkAudit.nextAudit} - never itself persisted.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ComplianceFrameworkSummary")
public class ComplianceFrameworkSummaryResponse {

    private String framework;
    private String displayName;
    private String status;
    private double score;
    private int totalControls;
    private int implementedControls;
    private int partialControls;
    private int gapControls;
    private String lastAssessed;
    private String nextAudit;
    private String icon;
}
