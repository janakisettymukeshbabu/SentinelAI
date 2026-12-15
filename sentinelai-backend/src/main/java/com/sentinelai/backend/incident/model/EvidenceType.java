package com.sentinelai.backend.incident.model;

/**
 * Mirrors the frontend's {@code IncidentEvidence.type} union (see
 * {@code src/types/incident.types.ts}):
 * {@code 'log' | 'screenshot' | 'pcap' | 'memory_dump' | 'document' | 'other'}.
 */
public enum EvidenceType {

    LOG("log"),
    SCREENSHOT("screenshot"),
    PCAP("pcap"),
    MEMORY_DUMP("memory_dump"),
    DOCUMENT("document"),
    OTHER("other");

    private final String value;

    EvidenceType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static EvidenceType fromValue(String value) {
        for (EvidenceType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown evidence type: " + value);
    }
}
