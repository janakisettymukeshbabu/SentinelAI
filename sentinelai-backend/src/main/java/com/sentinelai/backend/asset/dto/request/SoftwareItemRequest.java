package com.sentinelai.backend.asset.dto.request;

import com.sentinelai.backend.common.annotation.ValidEnum;
import com.sentinelai.backend.asset.model.LicenseStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Schema(name = "SoftwareItemRequest")
public class SoftwareItemRequest {

    @NotBlank(message = "Software name is required")
    private String name;

    @NotBlank(message = "Version is required")
    private String version;

    @NotBlank(message = "Vendor is required")
    private String vendor;

    @NotBlank(message = "License status is required")
    @ValidEnum(enumClass = LicenseStatus.class, caseSensitive = false, message = "Invalid license status")
    private String licenseStatus;

    @Min(value = 0, message = "Vulnerabilities cannot be negative")
    private int vulnerabilities;

    private Instant installedAt;
}
