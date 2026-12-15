package com.sentinelai.backend.governance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mirrors the frontend's {@code PolicyRow} exactly (see
 * {@code src/pages/governance/PolicyManagementPage.tsx}), plus
 * {@code description}/{@code content} for the full document (not shown in
 * the table, but a real policy record needs a body).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "Policy")
public class PolicyResponse {

    private String id;
    private String title;
    private String category;
    private String version;
    private String status;
    private String owner;
    private String ownerUserId;
    private String reviewerUserId;
    private java.util.List<String> linkedControlIds;
    private java.util.List<String> linkedFrameworks;
    private String lastReviewed;
    private String nextReview;
    private String description;
    private String content;
}
