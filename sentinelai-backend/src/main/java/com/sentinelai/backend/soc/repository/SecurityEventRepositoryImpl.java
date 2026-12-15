package com.sentinelai.backend.soc.repository;

import com.sentinelai.backend.soc.model.SecurityEvent;
import com.sentinelai.backend.soc.model.ThreatSeverity;
import com.sentinelai.backend.soc.model.ThreatStatus;
import com.sentinelai.backend.soc.model.ThreatType;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationExpression;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ArithmeticOperators;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Backs {@link SecurityEventRepositoryCustom}. Named
 * {@code SecurityEventRepositoryImpl} - Spring Data's fragment-detection
 * convention - so it's automatically wired in wherever
 * {@code SecurityEventRepository} is injected.
 *
 * <p>{@link #countByHourSince} runs three separate, simple aggregations
 * (total / high-severity / blocked) rather than one aggregation with
 * conditional-sum accumulators - trading a little efficiency for
 * straightforward, easily-verified query logic.</p>
 */
@Repository
@RequiredArgsConstructor
public class SecurityEventRepositoryImpl implements SecurityEventRepositoryCustom {

    private static final double MILLIS_PER_MINUTE = 60_000.0;

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<SecurityEvent> search(ThreatSeverity severity,
                                       ThreatStatus status,
                                       ThreatType threatType,
                                       String searchText,
                                       Pageable pageable) {

        Criteria root = Criteria.where("deleted").is(false);

        if (severity != null) {
            root = root.and("severity").is(severity.name());
        }
        if (status != null) {
            root = root.and("status").is(status.name());
        }
        if (threatType != null) {
            root = root.and("threatType").is(threatType.name());
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            root = root.orOperator(
                    Criteria.where("sourceIp").regex(pattern),
                    Criteria.where("target").regex(pattern),
                    Criteria.where("description").regex(pattern)
            );
        }

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), SecurityEvent.class);

        return new PageImpl<>(mongoTemplate.find(query, SecurityEvent.class), pageable, total);
    }

    @Override
    public List<HourlyBucket> countByHourSince(Instant since) {
        Map<String, Long> totalByHour = groupByHour(Criteria.where("deleted").is(false).and("createdAt").gte(since));
        Map<String, Long> highSeverityByHour = groupByHour(Criteria.where("deleted").is(false).and("createdAt").gte(since)
                .and("severity").in(ThreatSeverity.CRITICAL.name(), ThreatSeverity.HIGH.name()));
        Map<String, Long> blockedByHour = groupByHour(Criteria.where("deleted").is(false).and("createdAt").gte(since)
                .and("status").is(ThreatStatus.BLOCKED.name()));

        List<HourlyBucket> buckets = new ArrayList<>();
        for (Map.Entry<String, Long> entry : totalByHour.entrySet()) {
            String hourKey = entry.getKey();
            buckets.add(new HourlyBucket(
                    hourKey,
                    entry.getValue(),
                    highSeverityByHour.getOrDefault(hourKey, 0L),
                    blockedByHour.getOrDefault(hourKey, 0L)));
        }
        return buckets;
    }

    @Override
    public Map<ThreatType, Long> topThreatTypesSince(Instant since, int limit) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false).and("createdAt").gte(since)),
                Aggregation.group("threatType").count().as("count"),
                Aggregation.sort(Sort.Direction.DESC, "count"),
                Aggregation.limit(limit)
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "security_events", Document.class);

        Map<ThreatType, Long> counts = new LinkedHashMap<>();
        for (Document doc : results.getMappedResults()) {
            String typeName = doc.getString("_id");
            if (typeName != null) {
                Number count = doc.get("count", Number.class);
                counts.put(ThreatType.valueOf(typeName), count == null ? 0L : count.longValue());
            }
        }
        return counts;
    }

    @Override
    public double averageResolutionMinutes() {
        AggregationExpression subtractMillis = ArithmeticOperators.valueOf("resolvedAt").subtract("createdAt");
        AggregationExpression minutes = ArithmeticOperators.valueOf(subtractMillis).divideBy(MILLIS_PER_MINUTE);

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false).and("resolvedAt").ne(null)),
                Aggregation.project().and(minutes).as("resolutionMinutes"),
                Aggregation.group().avg("resolutionMinutes").as("avgMinutes")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "security_events", Document.class);
        Document result = results.getUniqueMappedResult();
        if (result == null) {
            return 0.0;
        }
        Number avg = result.get("avgMinutes", Number.class);
        return avg == null ? 0.0 : avg.doubleValue();
    }

    private Map<String, Long> groupByHour(Criteria matchCriteria) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(matchCriteria),
                Aggregation.project()
                        .and(DateOperators.dateOf("createdAt").toString("%Y-%m-%dT%H"))
                        .as("hourKey"),
                Aggregation.group("hourKey").count().as("count")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "security_events", Document.class);

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Document doc : results.getMappedResults()) {
            String hourKey = doc.getString("_id");
            Number count = doc.get("count", Number.class);
            if (hourKey != null) {
                counts.put(hourKey, count == null ? 0L : count.longValue());
            }
        }
        return counts;
    }
}
