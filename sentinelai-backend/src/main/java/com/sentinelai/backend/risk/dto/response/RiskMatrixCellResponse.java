package com.sentinelai.backend.risk.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code RiskMatrixCell} exactly (see
 * {@code src/types/risk.types.ts}). Returned as a flat list (one entry per
 * populated {@code (likelihood, impact)} pair) by {@code GET /api/v1/risks/matrix}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "RiskMatrixCell")
public class RiskMatrixCellResponse {

    private int likelihood;
    private int impact;
    private int count;
    private String level;
    private List<String> risks;
}
