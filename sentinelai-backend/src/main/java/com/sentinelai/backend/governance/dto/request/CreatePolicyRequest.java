package com.sentinelai.backend.governance.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Note: {@code status} is not settable here - every new policy starts as
 * {@code DRAFT}, matching a real policy lifecycle (nothing is published
 * pre-reviewed).
 */
@Getter
@Setter
@Schema(name = "CreatePolicyRequest")
public class CreatePolicyRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Category is required")
    private String category;

    private String version;

    private String owner;

    private String description;

    private String content;

    private Instant lastReviewed;

    private Instant nextReview;
}
