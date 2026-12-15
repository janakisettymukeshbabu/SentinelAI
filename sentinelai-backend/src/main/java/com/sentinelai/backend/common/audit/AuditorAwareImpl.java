package com.sentinelai.backend.common.audit;

import com.sentinelai.backend.common.constants.AppConstants;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Supplies the "who" for {@code @CreatedBy}/{@code @LastModifiedBy} on
 * {@link BaseEntity}.
 *
 * <p><strong>Module 0 scaffold:</strong> no authentication is wired yet, so
 * every write is attributed to {@link AppConstants#SYSTEM_AUDITOR}. Once the
 * Auth module populates {@code SecurityContextHolder} with a
 * {@code UserPrincipal}, this class starts resolving the real actor - no
 * changes are needed anywhere else, since every module already depends on
 * this bean by its {@code auditorAware} name.</p>
 */
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return Optional.of(AppConstants.SYSTEM_AUDITOR);
        }

        return Optional.of(authentication.getName());
    }
}
