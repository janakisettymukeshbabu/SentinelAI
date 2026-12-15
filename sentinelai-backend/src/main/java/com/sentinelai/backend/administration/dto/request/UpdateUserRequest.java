package com.sentinelai.backend.administration.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Every field is optional - {@code null} means "leave unchanged".
 * Deliberately excludes {@code email} (changing a login identifier is
 * sensitive enough to warrant its own dedicated, more carefully-audited flow
 * - out of this module's scope), {@code password} (handled by
 * {@code POST /{id}/reset-password}, which - like creation - returns a new
 * temporary password rather than accepting a client-supplied one), and
 * {@code role} (handled by {@code PATCH /{id}/role}, restricted to
 * {@code SUPER_ADMIN} - keeping it off this general update path closes off
 * a privilege-escalation route for any caller who only holds the broader
 * {@code admin} authority).
 */
@Getter
@Setter
@Schema(name = "UpdateUserRequest")
public class UpdateUserRequest {

    private String name;

    private String department;

    private List<String> permissions;
}
