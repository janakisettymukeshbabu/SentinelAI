package com.sentinelai.backend.soc.repository;

import com.sentinelai.backend.soc.model.SecurityEvent;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatStatus;
import com.sentinelai.backend.soc.model.ThreatType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Accepts typed, already-parsed filter values rather than the
 * {@code SecurityEventFilterRequest} DTO directly - keeping the repository
 * layer free of any dependency on the web/DTO layer, same convention as
 * every other module's custom repository fragment.
 */
public interface SecurityEventRepositoryCustom {

    Page<SecurityEvent> search(ThreatSeverity severity,
                                ThreatStatus status,
                                ThreatType threatType,
                                String searchText,
                                Pageable pageable);

    /** Hourly (events, highSeverityEvents, blocked) counts since {@code since}, keyed by {@code "yyyy-MM-dd'T'HH"}. */
    List<HourlyBucket> countByHourSince(Instant since);

    /** Top threat types by hit count since {@code since}, descending. */
    Map<ThreatType, Long> topThreatTypesSince(Instant since, int limit);

    /** Average minutes between detection and resolution across terminal-state events; 0 if none. */
    double averageResolutionMinutes();

    record HourlyBucket(String hourKey, long total, long highSeverity, long blocked) {
    }
}
