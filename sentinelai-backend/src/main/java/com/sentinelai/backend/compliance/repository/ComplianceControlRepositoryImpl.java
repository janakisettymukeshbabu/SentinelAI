package com.sentinelai.backend.compliance.repository;

import com.sentinelai.backend.compliance.model.ComplianceControl;
import com.sentinelai.backend.compliance.model.ComplianceFramework;
import com.sentinelai.backend.compliance.model.ControlStatus;
import com.sentinelai.backend.compliance.model.EvidenceStatus;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.regex.Pattern;

/**
 * Backs {@link ComplianceControlRepositoryCustom}. Named
 * {@code ComplianceControlRepositoryImpl} - Spring Data's fragment-detection
 * convention - so it's automatically wired in wherever
 * {@code ComplianceControlRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class ComplianceControlRepositoryImpl implements ComplianceControlRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<ComplianceControl> search(ComplianceFramework framework,
                                           ControlStatus status,
                                           String category,
                                           String searchText,
                                           Pageable pageable) {

        Criteria root = Criteria.where("deleted").is(false);

        if (framework != null) {
            root = root.and("framework").is(framework.name());
        }
        if (status != null) {
            root = root.and("status").is(status.name());
        }
        if (category != null && !category.isBlank()) {
            root = root.and("category").is(category);
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            root = root.orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("controlId").regex(pattern)
            );
        }

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), ComplianceControl.class);

        return new PageImpl<>(mongoTemplate.find(query, ComplianceControl.class), pageable, total);
    }

    @Override
    public long countPendingEvidence() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)),
                Aggregation.unwind("evidence"),
                Aggregation.match(Criteria.where("evidence.status").is(EvidenceStatus.PENDING_REVIEW.name())),
                Aggregation.count().as("total")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "compliance_controls", Document.class);
        Document result = results.getUniqueMappedResult();
        if (result == null) {
            return 0L;
        }
        Number total = result.get("total", Number.class);
        return total == null ? 0L : total.longValue();
    }
}
