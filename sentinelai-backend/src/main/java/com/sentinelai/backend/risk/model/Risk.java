package com.sentinelai.backend.risk.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The persisted risk record. Mirrors the frontend's {@code Risk} (see
 * {@code src/types/risk.types.ts}), with {@code identifiedAt}/
 * {@code updatedAt} reused directly from {@link BaseEntity#getCreatedAt()}/
 * {@link BaseEntity#getUpdatedAt()} rather than duplicated - same convention
 * as Asset/Incident/Vulnerability.
 *
 * <p>{@code riskScore} is always server-computed as
 * {@code likelihood * impact} (the standard 5x5 risk-matrix formula) rather
 * than trusted from client input - see {@code RiskServiceImpl}. {@code level}
 * defaults from {@code riskScore} via the same thresholds when not supplied
 * explicitly, but can be overridden by the caller (matching the
 * Incident module's severity-to-priority defaulting pattern).</p>
 *
 * <p>{@code affectedAssets} stores {@code Asset} ids/names as plain strings,
 * the same decoupled reference-by-id pattern used throughout - this module
 * never queries or depends on {@code AssetRepository}.</p>
 */
@Document(collection = "risks")
@CompoundIndexes({
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}"),
        @CompoundIndex(name = "status_level_idx", def = "{'status': 1, 'level': 1}")
})
@Getter
@Setter
public class Risk extends BaseEntity {

    private String title;

    private String description;

    @Indexed
    private RiskCategory category;

    @Indexed
    private RiskStatus status = RiskStatus.IDENTIFIED;

    @Indexed
    private RiskLevel level;

    private int likelihood;

    private int impact;

    private double riskScore;

    private Double residualRisk;

    private String owner;

    private String department;

    private List<String> tags = new ArrayList<>();

    private List<String> affectedAssets = new ArrayList<>();

    private List<RiskTreatment> treatments = new ArrayList<>();

    private Instant reviewDate;

    private RiskPrediction aiPrediction;
}
