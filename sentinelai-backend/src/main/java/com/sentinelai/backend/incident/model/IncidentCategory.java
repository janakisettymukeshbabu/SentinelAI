package com.sentinelai.backend.incident.model;

/**
 * Mirrors the frontend's {@code IncidentCategory} union exactly (see
 * {@code src/types/incident.types.ts}).
 */
public enum IncidentCategory {

    MALWARE("malware"),
    PHISHING("phishing"),
    DATA_BREACH("data_breach"),
    UNAUTHORIZED_ACCESS("unauthorized_access"),
    DDOS("ddos"),
    INSIDER_THREAT("insider_threat"),
    RANSOMWARE("ransomware"),
    VULNERABILITY_EXPLOIT("vulnerability_exploit"),
    SOCIAL_ENGINEERING("social_engineering"),
    OTHER("other");

    private final String value;

    IncidentCategory(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static IncidentCategory fromValue(String value) {
        for (IncidentCategory category : values()) {
            if (category.value.equalsIgnoreCase(value)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown incident category: " + value);
    }
}
