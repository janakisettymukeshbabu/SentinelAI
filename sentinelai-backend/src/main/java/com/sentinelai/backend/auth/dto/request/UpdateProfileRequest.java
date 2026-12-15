package com.sentinelai.backend.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "UpdateProfileRequest")
public class UpdateProfileRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String avatar;
}