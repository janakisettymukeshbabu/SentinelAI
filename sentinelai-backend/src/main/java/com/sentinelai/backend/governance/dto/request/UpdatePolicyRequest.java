package com.sentinelai.backend.governance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Every field is optional - {@code null} means "leave unchanged". Status is
 * excluded here; use {@code PATCH /{id}/status}, same separation-of-concerns
 * convention as every other module.
 */
@Getter
@Setter
@Schema(name = "UpdatePolicyRequest")
public class UpdatePolicyRequest {

    private String title;

    private String category;

    private String version;

    private String owner;

    private String description;

    private String content;

    private Instant lastReviewed;

    private Instant nextReview;
}
