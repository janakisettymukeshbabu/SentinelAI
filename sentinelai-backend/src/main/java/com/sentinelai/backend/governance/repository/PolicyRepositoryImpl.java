package com.sentinelai.backend.governance.repository;

import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;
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

@Repository
@RequiredArgsConstructor
public class PolicyRepositoryImpl implements PolicyRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Policy> search(PolicyStatus status,
                                String category,
                                Boolean overdueOnly,
                                String searchText,
                                Pageable pageable) {

        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("deleted").is(false));

        if (status != null) {
            conditions.add(Criteria.where("status").is(status.name()));
        }
        if (category != null && !category.isBlank()) {
            conditions.add(Criteria.where("category").is(category));
        }
        if (Boolean.TRUE.equals(overdueOnly)) {
            conditions.add(Criteria.where("nextReview").lt(Instant.now()));
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("category").regex(pattern),
                    Criteria.where("owner").regex(pattern)
            ));
        }

        Criteria root = new Criteria().andOperator(conditions.toArray(new Criteria[0]));

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), Policy.class);

        return new PageImpl<>(mongoTemplate.find(query, Policy.class), pageable, total);
    }
}
