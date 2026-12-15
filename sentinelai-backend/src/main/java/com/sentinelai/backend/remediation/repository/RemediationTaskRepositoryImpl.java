package com.sentinelai.backend.remediation.repository;

import com.sentinelai.backend.remediation.model.RemediationPriority;
import com.sentinelai.backend.remediation.model.RemediationSourceType;
import com.sentinelai.backend.remediation.model.RemediationStatus;
import com.sentinelai.backend.remediation.model.RemediationTask;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Repository
@RequiredArgsConstructor
public class RemediationTaskRepositoryImpl implements RemediationTaskRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<RemediationTask> search(
            RemediationStatus status,
            RemediationSourceType sourceType,
            String assigneeId,
            RemediationPriority priority,
            String search,
            Pageable pageable) {

        List<Criteria> criteriaList = new ArrayList<>();
        criteriaList.add(Criteria.where("deleted").is(false));

        if (status != null) {
            criteriaList.add(Criteria.where("status").is(status.name()));
        }
        if (sourceType != null) {
            criteriaList.add(Criteria.where("sourceEntityType").is(sourceType.name()));
        }
        if (assigneeId != null && !assigneeId.isBlank()) {
            criteriaList.add(Criteria.where("assigneeId").is(assigneeId));
        }
        if (priority != null) {
            criteriaList.add(Criteria.where("priority").is(priority.name()));
        }
        if (search != null && !search.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(search), Pattern.CASE_INSENSITIVE);
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("taskId").regex(pattern),
                    Criteria.where("sourceEntityId").regex(pattern),
                    Criteria.where("sourceEntityName").regex(pattern)
            ));
        }

        Criteria root = new Criteria().andOperator(criteriaList.toArray(new Criteria[0]));
        Query countQuery = new Query(root);
        long total = mongoTemplate.count(countQuery, RemediationTask.class);

        Query query = new Query(root).with(pageable);
        List<RemediationTask> content = mongoTemplate.find(query, RemediationTask.class);

        return new PageImpl<>(content, pageable, total);
    }
}
