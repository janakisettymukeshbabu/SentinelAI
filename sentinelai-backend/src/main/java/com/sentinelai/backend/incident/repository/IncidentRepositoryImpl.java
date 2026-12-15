package com.sentinelai.backend.incident.repository;

import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentCategory;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Backs {@link IncidentRepositoryCustom}. Named {@code IncidentRepositoryImpl} -
 * Spring Data's fragment-detection convention - so it's automatically wired
 * in wherever {@code IncidentRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class IncidentRepositoryImpl implements IncidentRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Incident> search(IncidentSeverity severity,
                                  IncidentStatus status,
                                  IncidentCategory category,
                                  String assigneeId,
                                  Boolean assigned,
                                  String reporterId,
                                  String affectedAsset,
                                  String searchText,
                                  Pageable pageable) {

        List<Criteria> criteriaList = new ArrayList<>();
        criteriaList.add(Criteria.where("deleted").is(false));

        if (severity != null) {
            criteriaList.add(Criteria.where("severity").is(severity.name()));
        }
        if (status != null) {
            criteriaList.add(Criteria.where("status").is(status.name()));
        }
        if (category != null) {
            criteriaList.add(Criteria.where("category").is(category.name()));
        }
        if (assigneeId != null && !assigneeId.isBlank()) {
            criteriaList.add(Criteria.where("assigneeId").is(assigneeId));
        } else if (assigned != null) {
            if (assigned) {
                criteriaList.add(Criteria.where("assigneeId").ne(null));
            } else {
                criteriaList.add(Criteria.where("assigneeId").isNull());
            }
        }
        
        if (reporterId != null && !reporterId.isBlank()) {
            criteriaList.add(Criteria.where("reporterId").is(reporterId));
        }
        if (affectedAsset != null && !affectedAsset.isBlank()) {
            criteriaList.add(Criteria.where("affectedAssets").is(affectedAsset));
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText.trim()), Pattern.CASE_INSENSITIVE);
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("id").regex(pattern),
                    Criteria.where("title").regex(pattern),
                    Criteria.where("description").regex(pattern),
                    Criteria.where("category").regex(pattern),
                    Criteria.where("tags").regex(pattern)
            ));
        }

        Criteria root = criteriaList.size() == 1 ? criteriaList.get(0) : new Criteria().andOperator(criteriaList.toArray(new Criteria[0]));
        Query countQuery = new Query(root);
        long total = mongoTemplate.count(countQuery, Incident.class);

        Query query = new Query(root).with(pageable);
        return new PageImpl<>(mongoTemplate.find(query, Incident.class), pageable, total);
    }

    @Override
    public double averageMttr() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)
                        .and("status").is(IncidentStatus.RESOLVED.name())
                        .and("metrics.mttr").ne(null)),
                Aggregation.group().avg("metrics.mttr").as("avgMttr")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "incidents", Document.class);
        Document result = results.getUniqueMappedResult();
        if (result == null) {
            return 0.0;
        }
        Number avg = result.get("avgMttr", Number.class);
        return avg == null ? 0.0 : avg.doubleValue();
    }
}
