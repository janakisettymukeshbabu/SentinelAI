package com.sentinelai.backend.remediation.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemediationTimelineEvent {

    private String id;
    private Instant timestamp;
    private String title;
    private String description;
    private String type; // e.g. "INFO", "ASSIGNMENT", "STATUS", "RESOLVED", "VERIFIED", "CLOSED"
    private String user;
    private String actorId;
    private String actorName;
    private String action;
    private String note;
}
