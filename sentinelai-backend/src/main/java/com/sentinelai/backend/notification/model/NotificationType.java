package com.sentinelai.backend.notification.model;

public enum NotificationType {
    INCIDENT_CREATED,
    INCIDENT_ASSIGNED,
    INCIDENT_REASSIGNED,
    STATUS_CHANGED,
    COMMENT_ADDED,
    INCIDENT_RESOLVED,
    INCIDENT_CLOSED,
    // Phase 2.1 Remediation Task notifications
    TASK_ASSIGNED,
    TASK_STATUS_CHANGED,
    TASK_RESOLVED,
    TASK_VERIFIED,
    TASK_CLOSED
}
