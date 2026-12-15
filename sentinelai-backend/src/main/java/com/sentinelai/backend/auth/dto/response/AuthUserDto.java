package com.sentinelai.backend.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mirrors the frontend's {@code AuthUser} exactly (see {@code src/types/auth.types.ts}):
 * <pre>
 * interface AuthUser {
 *   id: string; name: string; email: string; role: string; avatar?: string;
 *   department?: string; permissions: string[]; lastLogin?: string; mfaEnabled: boolean;
 * }
 * </pre>
 * Never includes {@code passwordHash} or any other sensitive field - built
 * exclusively via {@code AuthUserMapper} from {@code User}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "AuthUser")
public class AuthUserDto {

    private String id;
    private String name;
    private String email;
    private String role;
    private String avatar;
    private String department;
    private String status;
    private List<String> permissions;
    private String lastLogin;
    private boolean mfaEnabled;
}
