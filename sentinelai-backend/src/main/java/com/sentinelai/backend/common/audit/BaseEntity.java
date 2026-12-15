package com.sentinelai.backend.common.audit;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;

import java.io.Serializable;
import java.time.Instant;

/**
 * Base class for every persisted document across every module.
 *
 * <p>Provides:
 * <ul>
 *   <li>{@code id} - Mongo-generated string identifier</li>
 *   <li>Created/modified timestamps and actor, populated automatically by
 *       Spring Data's auditing infrastructure ({@code @EnableMongoAuditing} in
 *       {@code SentinelAiApplication}, backed by {@code AuditorAwareImpl})</li>
 *   <li>{@code version} for optimistic locking</li>
 *   <li>{@code deleted} for soft-delete, honored by {@link BaseRepository}
 *       query helpers so records are never physically removed from the
 *       audit trail</li>
 * </ul>
 * Business modules extend this instead of redeclaring these fields.</p>
 */
@Getter
@Setter
public abstract class BaseEntity implements Serializable {

    @Id
    private String id;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedBy
    private String updatedBy;

    @Version
    private Long version;

    private boolean deleted = false;
}
