package com.sentinelai.backend.asset.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code SoftwareItem} exactly (see {@code src/types/asset.types.ts}).
 * Stored inline within {@code Asset.softwareInventory}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SoftwareItem {

    private String name;
    private String version;
    private String vendor;
    private LicenseStatus licenseStatus;
    private int vulnerabilities;
    private Instant installedAt;
}
