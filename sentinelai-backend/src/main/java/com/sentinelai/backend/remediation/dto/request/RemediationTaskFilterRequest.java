package com.sentinelai.backend.remediation.dto.request;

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
public class RemediationTaskFilterRequest {

    private String status;
    private String sourceEntityType;
    private String assigneeId;
    private String priority;
    private String search;

    public static boolean isBlankOrAll(String val) {
        return val == null || val.isBlank() || "all".equalsIgnoreCase(val.trim());
    }
}
