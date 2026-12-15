package com.sentinelai.backend.remediation.dto.response;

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
public class RemediationUserDto {

    private String id;
    private String name;
    private String email;
    private String role;
    private String avatar;
    private String department;
    private String status;
}
