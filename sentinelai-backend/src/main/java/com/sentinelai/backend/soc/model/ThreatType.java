package com.sentinelai.backend.soc.model;

/**
 * Threat/detection type. Covers the example categories shown on the
 * frontend's SOC Dashboard live feed (see {@code src/pages/soc/SOCDashboardPage.tsx}:
 * "Brute Force", "SQL Injection", "Port Scan", "Lateral Movement",
 * "Unusual Login", "C2 Communication") plus standard SOC taxonomy additions
 * (malware, DDoS, phishing, other) for a complete, real detection taxonomy -
 * that page has no dedicated types.ts/service.ts, so this enum is this
 * module's own contract, not an adaptation of an existing frontend union.
 */
public enum ThreatType {

    BRUTE_FORCE("brute_force"),
    SQL_INJECTION("sql_injection"),
    PORT_SCAN("port_scan"),
    LATERAL_MOVEMENT("lateral_movement"),
    UNUSUAL_LOGIN("unusual_login"),
    C2_COMMUNICATION("c2_communication"),
    MALWARE("malware"),
    DDOS("ddos"),
    PHISHING("phishing"),
    DATA_EXFILTRATION("data_exfiltration"),
    OTHER("other");

    private final String value;

    ThreatType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ThreatType fromValue(String value) {
        for (ThreatType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown threat type: " + value);
    }
}
