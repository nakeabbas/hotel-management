package com.hotelmanagement.common;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * Money as an amount plus ISO-4217 currency code. {@code BigDecimal} only: never {@code double},
 * which loses cents.
 */
public record Money(
        @NotNull @DecimalMin(value = "0.00", inclusive = true) @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotNull String currency) {

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        Currency.getInstance(currency); // throws IllegalArgumentException for an unknown code
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public Money multiply(int nights) {
        return new Money(amount.multiply(BigDecimal.valueOf(nights)), currency);
    }
}
