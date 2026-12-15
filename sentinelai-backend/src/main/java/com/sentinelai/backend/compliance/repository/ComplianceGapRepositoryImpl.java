package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ComplianceGap;
import com.sentinelai.backend.compliance.model.GapSeverity;
import com.sentinelai.backend.compliance.model.GapStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.regex.Pattern;

/**
 * Backs {@link ComplianceGapRepositoryCustom}. Named
 * {@code ComplianceGapRepositoryImpl} - Spring Data's fragment-detection
 * convention - so it's automatically wired in wherever
 * {@code ComplianceGapRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class ComplianceGapRepositoryImpl implements ComplianceGapRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<ComplianceGap> search(ComplianceFramework framework,
                                       GapSeverity severity,
                                       GapStatus status,
                                       String controlId,
                                       String searchText,
                                       Pageable pageable) {

        Criteria root = Criteria.where("deleted").is(false);

        if (framework != null) {
            root = root.and("framework").is(framework.name());
        }
        if (severity != null) {
            root = root.and("severity").is(severity.name());
        }
        if (status != null) {
            root = root.and("status").is(status.name());
        }
        if (controlId != null && !controlId.isBlank()) {
            root = root.and("controlId").is(controlId);
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            root = root.orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("description").regex(pattern)
            );
        }

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), ComplianceGap.class);

        return new PageImpl<>(mongoTemplate.find(query, ComplianceGap.class), pageable, total);
    }
}
