package com.sentinelai.backend.reporting.model;

import com.sentinelai.backend.common.audit.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * The persisted record for one generated executive report. Mirrors the
 * "Report Library" entries on the frontend's {@code ExecutiveReportsPage.tsx}
 * ({@code { title, type, date, pages }} - that page has no dedicated
 * types.ts/service.ts, so this entity is this module's own contract).
 *
 * <p>{@code generatedAt} reuses {@link BaseEntity#getCreatedAt()}, same
 * convention as every other module. Generation is synchronous
 * ({@code ReportServiceImpl.generate}) - a report reaches
 * {@link ReportStatus#COMPLETED} or {@link ReportStatus#FAILED} within the
 * same request, capturing a real, computed {@link ReportSummary} snapshot at
 * that moment. There is no update endpoint: a generated report's content is
 * historical record, not something to edit after the fact - only create
 * (regenerate) and delete are exposed.</p>
 *
 * <p>{@code pages} is a deterministic, documented estimate for display
 * purposes (see {@code ReportServiceImpl.estimatePageCount}) - no PDF is
 * actually rendered by this module.</p>
 */
@Document(collection = "reports")
@CompoundIndexes({
        @CompoundIndex(name = "createdAt_idx", def = "{'createdAt': -1}")
})
@Getter
@Setter
public class Report extends BaseEntity {

    private String title;

    @Indexed
    private ReportType type;

    @Indexed
    private ReportStatus status;

    private int pages;

    /** Nullable - null for system-generated reports. */
    private String generatedByUserId;

    /** Denormalized display string (email), captured at generation time. */
    private String generatedByName;

    /** Free-text reporting period label, e.g. {@code "Q2 2024"}. */
    private String periodLabel;

    private ReportSummary summary;

    /** Populated only when {@code status == FAILED}. */
    private String failureReason;
}
