package com.sentinelai.backend.audit.repository;

import com.sentinelai.backend.audit.model.AuditLog;
import com.sentinelai.backend.audit.model.AuditResult;
import com.sentinelai.backend.audit.model.AuditSeverity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Backs {@link AuditLogRepositoryCustom}. Named {@code AuditLogRepositoryImpl} -
 * Spring Data's fragment-detection convention - so it's automatically wired
 * in wherever {@code AuditLogRepository} is injected.
 *
 * <p>Builds each active filter as an independent {@link Criteria}, then
 * combines them with a single {@code andOperator} at the end - avoids any
 * ambiguity from chaining {@code .and(...)} calls that touch the same field
 * (e.g. a date range) or mixing them with an {@code orOperator} search
 * clause.</p>
 */
@Repository
@RequiredArgsConstructor
public class AuditLogRepositoryImpl implements AuditLogRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<AuditLog> search(String userId,
                                  String action,
                                  String resource,
                                  AuditResult result,
                                  AuditSeverity severity,
                                  String searchText,
                                  Instant dateFrom,
                                  Instant dateTo,
                                  Pageable pageable) {

        List<Criteria> conditions = new ArrayList<>();

        if (userId != null && !userId.isBlank()) {
            conditions.add(Criteria.where("userId").is(userId));
        }
        if (action != null && !action.isBlank()) {
            conditions.add(Criteria.where("action").is(action));
        }
        if (resource != null && !resource.isBlank()) {
            conditions.add(Criteria.where("resource").is(resource));
        }
        if (result != null) {
            conditions.add(Criteria.where("result").is(result.name()));
        }
        if (severity != null) {
            conditions.add(Criteria.where("severity").is(severity.name()));
        }
        if (dateFrom != null || dateTo != null) {
            Criteria timestampRange = Criteria.where("timestamp");
            if (dateFrom != null) {
                timestampRange = timestampRange.gte(dateFrom);
            }
            if (dateTo != null) {
                timestampRange = timestampRange.lte(dateTo);
            }
            conditions.add(timestampRange);
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("actor").regex(pattern),
                    Criteria.where("action").regex(pattern),
                    Criteria.where("resource").regex(pattern),
                    Criteria.where("ipAddress").regex(pattern)
            ));
        }

        Criteria root = conditions.isEmpty()
                ? new Criteria()
                : new Criteria().andOperator(conditions.toArray(new Criteria[0]));

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), AuditLog.class);

        return new PageImpl<>(mongoTemplate.find(query, AuditLog.class), pageable, total);
    }

    @Override
    public long countDistinctActiveUsersSince(Instant since) {
        Query query = Query.query(Criteria.where("timestamp").gte(since).and("userId").ne(null));
        return mongoTemplate.findDistinct(query, "userId", AuditLog.class, String.class).size();
    }
}
