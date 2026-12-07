package com.hotelmanagement.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Injecting a {@link Clock} instead of calling {@code Instant.now()} makes time-dependent
 * business rules (pricing, check-in windows, expiry) testable with a fixed clock.
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
