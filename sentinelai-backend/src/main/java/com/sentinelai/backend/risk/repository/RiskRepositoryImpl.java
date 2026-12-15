package com.sentinelai.backend.risk.repository;

import com.sentinelai.backend.risk.model.Risk;
import com.sentinelai.backend.risk.model.RiskCategory;
import com.sentinelai.backend.risk.model.RiskLevel;
import com.sentinelai.backend.risk.model.RiskStatus;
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

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Backs {@link RiskRepositoryCustom}. Named {@code RiskRepositoryImpl} -
 * Spring Data's fragment-detection convention - so it's automatically wired
 * in wherever {@code RiskRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class RiskRepositoryImpl implements RiskRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Risk> search(RiskCategory category,
                              RiskStatus status,
                              RiskLevel level,
                              String owner,
                              String affectedAsset,
                              String searchText,
                              Pageable pageable) {

        Criteria root = Criteria.where("deleted").is(false);

        if (category != null) {
            root = root.and("category").is(category.name());
        }
        if (status != null) {
            root = root.and("status").is(status.name());
        }
        if (level != null) {
            root = root.and("level").is(level.name());
        }
        if (owner != null && !owner.isBlank()) {
            root = root.and("owner").is(owner);
        }
        if (affectedAsset != null && !affectedAsset.isBlank()) {
            root = root.and("affectedAssets").is(affectedAsset);
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            root = root.orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("description").regex(pattern)
            );
        }

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), Risk.class);

        return new PageImpl<>(mongoTemplate.find(query, Risk.class), pageable, total);
    }

    @Override
    public List<RiskMatrixRow> findMatrixRows() {
        Query query = Query.query(Criteria.where("deleted").is(false));
        query.fields().include("likelihood", "impact", "level");

        return mongoTemplate.find(query, Risk.class).stream()
                .map(risk -> new RiskMatrixRow(risk.getLikelihood(), risk.getImpact(), risk.getLevel(), risk.getId()))
                .collect(Collectors.toList());
    }

    @Override
    public double averageRiskScore() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)),
                Aggregation.group().avg("riskScore").as("avgScore")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "risks", Document.class);
        Document result = results.getUniqueMappedResult();
        if (result == null) {
            return 0.0;
        }
        Number avg = result.get("avgScore", Number.class);
        return avg == null ? 0.0 : avg.doubleValue();
    }
}
