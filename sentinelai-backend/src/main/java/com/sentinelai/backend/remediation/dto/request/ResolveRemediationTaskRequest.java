package com.sentinelai.backend.remediation.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResolveRemediationTaskRequest {

    @NotBlank(message = "Resolution summary is required to resolve a task")
    private String resolutionSummary;

    private List<String> evidenceUrls;
}
