package com.sentinelai.backend.compliance.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "ComplianceEvidence")
public class ComplianceEvidenceDto {

    private String id;
    private String name;
    private String type;
    private String status;
    private String uploadedBy;
    private String uploadedAt;
    private String expiresAt;
    private String url;
    private String notes;
}
