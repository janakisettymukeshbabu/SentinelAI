package com.sentinelai.backend.soc.model;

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
 * The persisted SOC detection record. There is no dedicated frontend
 * types.ts/service.ts for the SOC module - {@code SOCDashboardPage.tsx} uses
 * inline, randomly-incrementing demo data with no real backing API. This
 * entity/module is the real, production-quality resource that a genuine
 * detection source (SIEM/IDS/firewall webhook - out of scope to build here)
 * would populate; {@code detectedAt} reuses {@link BaseEntity#getCreatedAt()},
 * same convention as every other module.
 *
 * <p>{@code target} and {@code relatedIncidentId} reference the Asset and
 * Incident modules respectively as plain decoupled strings - this module
 * never queries or depends on {@code AssetRepository}/{@code IncidentRepository}.</p>
 */
@Document(collection = "security_events")
@CompoundIndexes({
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}"),
        @CompoundIndex(name = "status_severity_idx", def = "{'status': 1, 'severity': 1}")
})
@Getter
@Setter
public class SecurityEvent extends BaseEntity {

    /** Source IP address, or the literal {@code "internal"} for internally-originated events. */
    private String sourceIp;

    @Indexed
    private ThreatType threatType;

    /** Free-text target identifier (hostname, asset name/id, or system label). */
    private String target;

    @Indexed
    private ThreatSeverity severity;

    @Indexed
    private ThreatStatus status = ThreatStatus.NEW;

    private String description;

    private Instant resolvedAt;

    /** References an Incident by id - plain decoupled string, not validated for existence here. */
    private String relatedIncidentId;

    /** Plain passthrough string per this module's own convention (no user lookup performed). */
    private String assignedTo;

    private List<String> tags = new ArrayList<>();

    /** Raw log/alert payload from the detection source, if captured. */
    private String rawData;
}
