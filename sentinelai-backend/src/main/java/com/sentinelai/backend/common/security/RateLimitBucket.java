package com.sentinelai.backend.common.security;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Shared MongoDB counter bucket for distributed rate limiting across multiple
 * SentinelAI application instances. Expired buckets are automatically cleaned up
 * via MongoDB TTL indexing on {@link #expiresAt}.
 */
@Document(collection = "rate_limit_buckets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitBucket {

    @Id
    private String id;

    private long count;

    @Indexed(expireAfter = "0s")
    private Instant expiresAt;
}
