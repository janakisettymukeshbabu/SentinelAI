package com.sentinelai.backend.ai.repository;

import com.sentinelai.backend.ai.model.ChatSession;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationExpression;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ArrayOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Backs {@link ChatSessionRepositoryCustom}. Named
 * {@code ChatSessionRepositoryImpl} - Spring Data's fragment-detection
 * convention - so it's automatically wired in wherever
 * {@code ChatSessionRepository} is injected.
 */
@Repository
@RequiredArgsConstructor
public class ChatSessionRepositoryImpl implements ChatSessionRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<ChatSession> search(String userId, String searchText, Pageable pageable) {
        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("deleted").is(false));
        conditions.add(Criteria.where("userId").is(userId));

        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("messages.content").regex(pattern)
            ));
        }

        Criteria root = new Criteria().andOperator(conditions.toArray(new Criteria[0]));

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), ChatSession.class);

        return new PageImpl<>(mongoTemplate.find(query, ChatSession.class), pageable, total);
    }

    @Override
    public long countAllMessages() {
        AggregationExpression messageCount = ArrayOperators.arrayOf("messages").length();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)),
                Aggregation.project().and(messageCount).as("messageCount"),
                Aggregation.group().sum("messageCount").as("total")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "chat_sessions", Document.class);
        Document result = results.getUniqueMappedResult();
        if (result == null) {
            return 0L;
        }
        Number total = result.get("total", Number.class);
        return total == null ? 0L : total.longValue();
    }

    @Override
    public long countSessionsSince(Instant since) {
        Query query = Query.query(Criteria.where("deleted").is(false).and("createdAt").gte(since));
        return mongoTemplate.count(query, ChatSession.class);
    }
}
