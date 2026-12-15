package com.sentinelai.backend.common.security;

import com.sentinelai.backend.user.model.Permission;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserStatus;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Spring Security's view of a {@link User}.
 *
 * <p>Authorities are the union of the user's role (prefixed {@code ROLE_},
 * Spring Security convention, e.g. {@code ROLE_ADMIN}) and their individual
 * permissions (unprefixed, e.g. {@code compliance}), so later modules can
 * write either {@code @PreAuthorize("hasRole('ADMIN')")} or
 * {@code @PreAuthorize("hasAuthority('compliance')")} depending on what
 * they're checking.</p>
 *
 * <p>{@link #getUsername()} returns the user's Mongo id (not their email) so
 * that {@code AuditorAwareImpl} (Module 0) and any {@code createdBy}/
 * {@code updatedBy} field naturally store a stable, immutable reference
 * rather than an email address that could change.</p>
 */
@Getter
public class UserPrincipal implements UserDetails, OAuth2User {

    private final String id;
    private final String email;
    private final String name;
    private final String passwordHash;
    private final Collection<? extends GrantedAuthority> authorities;
    private final boolean enabled;
    private final boolean accountNonLocked;
    private Map<String, Object> attributes;

    public UserPrincipal(User user, Instant now) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.name = user.getName();
        this.passwordHash = user.getPasswordHash();
        this.enabled = user.getStatus() != UserStatus.INACTIVE;
        this.accountNonLocked = user.getStatus() != UserStatus.LOCKED
                && (user.getLockedUntil() == null || user.getLockedUntil().isBefore(now));

        Stream<String> roleAuthority = Stream.of("ROLE_" + user.getRole().name());
        Stream<String> permissionAuthorities = user.getPermissions().stream().map(Permission::getValue);

        this.authorities = Stream.concat(roleAuthority, permissionAuthorities)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableList());
    }

    @Override
    public String getUsername() {
        return id;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public static List<String> authorityNames(UserPrincipal principal) {
        return principal.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public String getName() {
        return String.valueOf(id);
    }
}
