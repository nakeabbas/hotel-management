package com.hotelmanagement.config;

import com.hotelmanagement.audit.SpringSecurityAuditorAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA auditing: fills {@code created_at/by} and {@code updated_at/by} on every entity.
 * <p>
 * Declared in exactly one place. A second {@code @EnableJpaAuditing} elsewhere (for example on the
 * application class) registers a second {@code jpaAuditingHandler} and the context fails to start.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class JpaConfig {

    @Bean
    AuditorAware<String> auditorAware(SpringSecurityAuditorAware delegate) {
        return delegate;
    }
}
