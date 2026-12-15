package com.sentinelai.backend.reporting.repository;

import com.sentinelai.backend.reporting.model.Report;
import com.sentinelai.backend.reporting.model.ReportStatus;
import com.sentinelai.backend.reporting.model.ReportType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Backs {@link ReportRepositoryCustom}. Named {@code ReportRepositoryImpl} -
 * Spring Data's fragment-detection convention - so it's automatically wired
 * in wherever {@code ReportRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class ReportRepositoryImpl implements ReportRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Report> search(ReportType type, ReportStatus status, String searchText, Pageable pageable) {
        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("deleted").is(false));

        if (type != null) {
            conditions.add(Criteria.where("type").is(type.name()));
        }
        if (status != null) {
            conditions.add(Criteria.where("status").is(status.name()));
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("periodLabel").regex(pattern)
            ));
        }

        Criteria root = new Criteria().andOperator(conditions.toArray(new Criteria[0]));

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), Report.class);

        return new PageImpl<>(mongoTemplate.find(query, Report.class), pageable, total);
    }

    @Override
    public List<Report> findRecentCompletedOldestFirst(int limit) {
        Query query = Query.query(Criteria.where("deleted").is(false).and("status").is(ReportStatus.COMPLETED.name()))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(limit);

        List<Report> mostRecentFirst = mongoTemplate.find(query, Report.class);
        List<Report> oldestFirst = new ArrayList<>(mostRecentFirst);
        Collections.reverse(oldestFirst);
        return oldestFirst;
    }
}
