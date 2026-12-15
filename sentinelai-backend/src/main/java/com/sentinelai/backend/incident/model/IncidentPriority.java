package com.sentinelai.backend.incident.model;

/**
 * Backend-only incident triage priority (P1 = most urgent). Not part of the
 * frontend's {@code Incident} interface in {@code src/types/incident.types.ts} -
 * it is included as an additional field on {@code IncidentResponse} for SLA/
 * queueing purposes. This is safe: the frontend does not type-check extra
 * JSON properties on responses, so adding this field cannot break existing
 * screens - it is simply unused until a screen is built to read it.
 *
 * <p>Distinct from {@link IncidentSeverity} (technical impact) - priority
 * reflects response urgency and can diverge from severity based on business
 * context. When not supplied on creation, {@code IncidentServiceImpl} derives
 * a sensible default from severity (see {@code defaultPriorityFor}).</p>
 */
public enum IncidentPriority {

    P1("p1"),
    P2("p2"),
    P3("p3"),
    P4("p4");

    private final String value;

    IncidentPriority(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static IncidentPriority fromValue(String value) {
        for (IncidentPriority priority : values()) {
            if (priority.value.equalsIgnoreCase(value)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Unknown incident priority: " + value);
    }
}
