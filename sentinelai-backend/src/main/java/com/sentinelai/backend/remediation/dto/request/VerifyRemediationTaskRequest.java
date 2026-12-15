package com.sentinelai.backend.remediation.dto.request;

import jakarta.validation.constraints.NotBlank;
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
public class VerifyRemediationTaskRequest {

    @NotBlank(message = "Verification notes are required")
    private String verificationNotes;

    private Boolean approved;
}
