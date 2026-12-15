package com.sentinelai.backend.dashboard.repository;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dashboard has no entity/collection of its own - everything it shows is
 * aggregated from other modules' collections. This class is the one place
 * that talks to Mongo directly (via {@code MongoTemplate}) for the one query
 * shape Spring Data derived queries can't express: counts grouped by
 * calendar month. Everything else the dashboard needs is already exposed by
 * existing repositories/services from other modules and is used directly by
 * {@code DashboardServiceImpl} - no other new data-access code was needed.
 */
@Repository
@RequiredArgsConstructor
public class DashboardRepository {

    private final MongoTemplate mongoTemplate;

    /**
     * Counts non-deleted documents in {@code collectionName} with
     * {@code createdAt >= since}, grouped by {@code "yyyy-MM"}.
     * Used for the incidents/vulnerabilities series on the threat-trend chart.
     */
    public Map<String, Long> countByMonth(String collectionName, Instant since) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false).and("createdAt").gte(since)),
                Aggregation.project()
                        .and(DateOperators.dateOf("createdAt").toString("%Y-%m"))
                        .as("yearMonth"),
                Aggregation.group("yearMonth").count().as("count")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, collectionName, Document.class);

        Map<String, Long> counts = new LinkedHashMap<>();
        for (Document doc : results.getMappedResults()) {
            String yearMonth = doc.getString("_id");
            Number count = doc.get("count", Number.class);
            if (yearMonth != null) {
                counts.put(yearMonth, count == null ? 0L : count.longValue());
            }
        }
        return counts;
    }
}

