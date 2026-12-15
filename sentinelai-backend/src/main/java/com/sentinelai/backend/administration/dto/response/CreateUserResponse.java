package com.sentinelai.backend.administration.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Returned only from {@code POST /api/v1/administration/users} and
 * {@code POST /{id}/reset-password} - {@code temporaryPassword} is the raw,
 * newly-generated password, visible exactly this once. It is never
 * retrievable again (only its BCrypt hash is persisted) - the admin must
 * communicate it to the user out of band.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "CreateUserResponse")
public class CreateUserResponse {

    private AdminUserResponse user;
    private String temporaryPassword;
}
