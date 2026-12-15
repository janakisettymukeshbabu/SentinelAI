package com.sentinelai.backend.common.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Distributed rate limiter backed by atomic MongoDB {@code findAndModify} increments
 * so rate-limit enforcement works consistently across multiple application instances.
 *
 * <p>Falls back to a local Caffeine cache only when instantiated without a
 * {@link MongoTemplate} (e.g., isolated non-Spring unit tests).</p>
 */
@Service
@Slf4j
public class RateLimitingService {

    private static final long WINDOW_SECONDS = 60L;

    private final boolean enabled;
    private final MongoTemplate mongoTemplate;
    private final Clock clock;
    private final Cache<String, AtomicInteger> localFallbackCounts;

    @Autowired
    public RateLimitingService(
            @Value("${app.security.rate-limiting.enabled:true}") boolean enabled,
            @Nullable MongoTemplate mongoTemplate) {
        this(enabled, mongoTemplate, Clock.systemUTC());
    }

    public RateLimitingService(boolean enabled) {
        this(enabled, null, Clock.systemUTC());
    }

    RateLimitingService(boolean enabled, @Nullable MongoTemplate mongoTemplate, Clock clock) {
        this.enabled = enabled;
        this.mongoTemplate = mongoTemplate;
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.localFallbackCounts = mongoTemplate == null
                ? Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(1)).maximumSize(50_000).build()
                : null;
        if (mongoTemplate == null) {
            log.warn("RateLimitingService initialized without MongoTemplate; using single-JVM fallback cache.");
        }
    }

    /**
     * Checks if a request from the given key is allowed under the specified rate limit.
     *
     * @param key                 client identifier (e.g., client IP + endpoint)
     * @param maxRequestsPerMinute maximum permitted requests within the current 1-minute window
     * @return true if request is allowed, false if rate limit is exceeded
     */
    public boolean tryAcquire(String key, int maxRequestsPerMinute) {
        if (!enabled) {
            return true;
        }
        if (key == null || key.isBlank() || maxRequestsPerMinute <= 0) {
            return false;
        }

        long currentCount = mongoTemplate != null
                ? incrementDistributedBucket(key)
                : incrementLocalBucket(key);

        if (currentCount > maxRequestsPerMinute) {
            log.warn("Rate limit exceeded for key '{}' ({} > {} req/min)", key, currentCount, maxRequestsPerMinute);
            return false;
        }
        return true;
    }

    private long incrementDistributedBucket(String key) {
        long windowEpoch = clock.instant().getEpochSecond() / WINDOW_SECONDS;
        String bucketId = key + ":" + windowEpoch;
        // Keep the document slightly past the active minute boundary so TTL cleanup never races window reads.
        Instant expiresAt = Instant.ofEpochSecond((windowEpoch + 2) * WINDOW_SECONDS);

        Query query = Query.query(Criteria.where("_id").is(bucketId));
        Update update = new Update()
                .inc("count", 1L)
                .setOnInsert("expiresAt", expiresAt);
        FindAndModifyOptions options = FindAndModifyOptions.options().upsert(true).returnNew(true);

        try {
            RateLimitBucket bucket = mongoTemplate.findAndModify(query, update, options, RateLimitBucket.class);
            return bucket != null ? bucket.getCount() : 1L;
        } catch (DuplicateKeyException raceOnFirstInsert) {
            // Two instances raced on the exact first upsert in a brand-new window; retry against existing doc.
            RateLimitBucket bucket = mongoTemplate.findAndModify(query, new Update().inc("count", 1L),
                    FindAndModifyOptions.options().returnNew(true), RateLimitBucket.class);
            return bucket != null ? bucket.getCount() : 1L;
        }
    }

    private long incrementLocalBucket(String key) {
        AtomicInteger counter = localFallbackCounts.get(key, k -> new AtomicInteger(0));
        return counter.incrementAndGet();
    }

    public void reset(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        if (mongoTemplate != null) {
            mongoTemplate.remove(
                    Query.query(Criteria.where("_id").regex("^" + Pattern.quote(key) + ":")),
                    RateLimitBucket.class
            );
        } else if (localFallbackCounts != null) {
            localFallbackCounts.invalidate(key);
        }
    }

    public void clearAll() {
        if (mongoTemplate != null) {
            mongoTemplate.remove(new Query(), RateLimitBucket.class);
        } else if (localFallbackCounts != null) {
            localFallbackCounts.invalidateAll();
        }
    }
}
