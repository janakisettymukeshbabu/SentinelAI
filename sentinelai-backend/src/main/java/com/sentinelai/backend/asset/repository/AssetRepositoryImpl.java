package com.sentinelai.backend.asset.repository;

import com.sentinelai.backend.asset.model.Asset;
import com.sentinelai.backend.asset.model.AssetType;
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

import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Backs {@link AssetRepositoryCustom}. Named {@code AssetRepositoryImpl} -
 * Spring Data's fragment-detection convention - so it's automatically wired
 * in wherever {@code AssetRepository} (which extends both {@code BaseRepository<Asset>}
 * and {@code AssetRepositoryCustom}) is injected.
 */
@Repository
@RequiredArgsConstructor
public class AssetRepositoryImpl implements AssetRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Asset> search(AssetSearchCriteria criteria, Pageable pageable) {
        Criteria mongoCriteria = buildCriteria(criteria);

        Query query = Query.query(mongoCriteria).with(pageable);
        long total = mongoTemplate.count(Query.query(mongoCriteria), Asset.class);

        return new PageImpl<>(mongoTemplate.find(query, Asset.class), pageable, total);
    }

    @Override
    public Map<AssetType, Long> countGroupedByType() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)),
                Aggregation.group("type").count().as("count")
        );

        AggregationResults<Document> results = mongoTemplate.aggregate(aggregation, "assets", Document.class);

        Map<AssetType, Long> counts = new EnumMap<>(AssetType.class);
        for (AssetType type : AssetType.values()) {
            counts.put(type, 0L);
        }
        for (Document doc : results.getMappedResults()) {
            String typeName = doc.getString("_id");
            if (typeName != null) {
                Number count = doc.get("count", Number.class);
                counts.put(AssetType.valueOf(typeName), count == null ? 0L : count.longValue());
            }
        }
        return counts;
    }

    private Criteria buildCriteria(AssetSearchCriteria criteria) {
        Criteria root = Criteria.where("deleted").is(false);

        if (criteria.type() != null) {
            root = root.and("type").is(criteria.type().toUpperCase());
        }
        if (criteria.status() != null) {
            root = root.and("status").is(criteria.status().toUpperCase());
        }
        if (criteria.criticality() != null) {
            root = root.and("criticality").is(criteria.criticality().toUpperCase());
        }
        if (criteria.search() != null) {
            Pattern pattern = Pattern.compile(Pattern.quote(criteria.search()), Pattern.CASE_INSENSITIVE);
            root = root.orOperator(
                    Criteria.where("name").regex(pattern),
                    Criteria.where("hostname").regex(pattern),
                    Criteria.where("ipAddress").regex(pattern)
            );
        }
        return root;
    }
}

