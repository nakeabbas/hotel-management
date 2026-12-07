package com.hotelmanagement.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed application settings bound from {@code app.*}.
 * Validated at start-up, so a bad value fails fast instead of at the first request.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Security security,
        @Valid @NotNull Booking booking,
        @Valid @NotNull Cors cors) {

    public record Security(
            /** HMAC secret for signing JWTs. Must be at least 32 bytes for HS256. */
            @NotBlank String jwtSecret,
            @NotNull Duration jwtTtl,
            @NotBlank String issuer,
            @Valid @NotNull BootstrapAdmin bootstrapAdmin) {
    }

    public record BootstrapAdmin(
            boolean enabled,
            String email,
            String password,
            String fullName) {
    }

    public record Booking(
            /** Maximum nights a single reservation may span. */
            int maxNights,
            /** How far ahead a room can be booked. */
            int maxDaysInAdvance,
            /** Minutes a pending reservation holds a room before it expires. */
            int holdMinutes,
            /** Tax rate applied to the room total, e.g. 0.16 for 16%. */
            @NotNull java.math.BigDecimal taxRate,
            @NotBlank String currency) {
    }

    public record Cors(@NotNull List<String> allowedOrigins) {
    }
}
