package com.hotelmanagement.billing;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/**
 * Human-readable invoice numbers: {@code INV-20260115-4821}.
 * <p>
 * The random suffix keeps numbers unique per instance without a shared counter; the unique
 * constraint on {@code invoice_number} is the real guarantee. For strictly sequential numbering
 * (a legal requirement in some countries) use a database sequence instead.
 */
@Component
public class InvoiceNumberGenerator {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private final Clock clock;

    public InvoiceNumberGenerator(Clock clock) {
        this.clock = clock;
    }

    public String next() {
        return "INV-%s-%04d".formatted(
                LocalDate.now(clock).format(DAY), ThreadLocalRandom.current().nextInt(0, 10_000));
    }
}
