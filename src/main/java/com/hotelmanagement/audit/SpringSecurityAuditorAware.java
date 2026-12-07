package com.hotelmanagement.audit;

import java.util.Optional;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Tells Spring Data JPA auditing who made the change: the authenticated principal, or
 * {@code system} for work done outside a request (start-up seeding, scheduled jobs).
 * <p>
 * Exposed as the {@code auditorAware} bean by {@link com.hotelmanagement.config.JpaConfig}.
 */
@Component
public class SpringSecurityAuditorAware implements AuditorAware<String> {

    private static final String SYSTEM = "system";

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.of(SYSTEM);
        }
        return Optional.of(authentication.getName());
    }
}
