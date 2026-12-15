package com.sentinelai.backend.compliance.model;

import java.util.EnumMap;
import java.util.Map;

/**
 * Static presentation metadata for each {@link ComplianceFramework} - the
 * standard, universally-recognized display name and an icon key for the
 * frontend to map to its own icon set. This is fixed reference data (these
 * frameworks' names don't change), not user-editable business data, so it
 * lives as a compile-time constant rather than a database collection.
 */
public final class FrameworkDisplay {

    private static final Map<ComplianceFramework, String> DISPLAY_NAMES = new EnumMap<>(ComplianceFramework.class);
    private static final Map<ComplianceFramework, String> ICONS = new EnumMap<>(ComplianceFramework.class);

    static {
        DISPLAY_NAMES.put(ComplianceFramework.ISO27001, "ISO 27001");
        DISPLAY_NAMES.put(ComplianceFramework.SOC2, "SOC 2");
        DISPLAY_NAMES.put(ComplianceFramework.NIST, "NIST CSF");
        DISPLAY_NAMES.put(ComplianceFramework.GDPR, "GDPR");
        DISPLAY_NAMES.put(ComplianceFramework.PCI_DSS, "PCI DSS");
        DISPLAY_NAMES.put(ComplianceFramework.HIPAA, "HIPAA");
        DISPLAY_NAMES.put(ComplianceFramework.CIS, "CIS Controls");
        DISPLAY_NAMES.put(ComplianceFramework.CMMC, "CMMC");

        ICONS.put(ComplianceFramework.ISO27001, "shield-check");
        ICONS.put(ComplianceFramework.SOC2, "file-check");
        ICONS.put(ComplianceFramework.NIST, "landmark");
        ICONS.put(ComplianceFramework.GDPR, "lock");
        ICONS.put(ComplianceFramework.PCI_DSS, "credit-card");
        ICONS.put(ComplianceFramework.HIPAA, "heart-pulse");
        ICONS.put(ComplianceFramework.CIS, "list-checks");
        ICONS.put(ComplianceFramework.CMMC, "badge-check");
    }

    private FrameworkDisplay() {
        // utility class
    }

    public static String displayNameFor(ComplianceFramework framework) {
        return DISPLAY_NAMES.get(framework);
    }

    public static String iconFor(ComplianceFramework framework) {
        return ICONS.get(framework);
    }
}
