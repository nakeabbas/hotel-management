package com.hotelmanagement.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.reservation.Reservation;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvoiceTest {

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        Room room = new Room("101", 1, RoomType.DOUBLE, new BigDecimal("100.00"));
        Guest guest = new Guest("Ada", "Lovelace", "ada@example.com", null, null, null);
        Reservation reservation = new Reservation(room, guest, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 3), 2,
                new BigDecimal("100.00"), new BigDecimal("200.00"), new BigDecimal("32.00"), "USD", null);
        invoice = new Invoice(reservation, "INV-20260401-0001", "USD");
    }

    @Test
    void totalFollowsTheLines() {
        invoice.addLine("Room 101 x 2 nights", new BigDecimal("2"), new BigDecimal("100.00"));
        invoice.addLine("Minibar", new BigDecimal("1"), new BigDecimal("15.50"));

        assertThat(invoice.getTotalAmount()).isEqualByComparingTo("215.50");
        assertThat(invoice.balance()).isEqualByComparingTo("215.50");
    }

    @Test
    void payingInFullMarksTheInvoicePaid() {
        invoice.addLine("Room", new BigDecimal("1"), new BigDecimal("200.00"));

        invoice.registerPayment(new BigDecimal("200.00"));

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoice.balance()).isEqualByComparingTo("0.00");
    }

    @Test
    void overpaymentIsRejected() {
        invoice.addLine("Room", new BigDecimal("1"), new BigDecimal("200.00"));

        assertThatThrownBy(() -> invoice.registerPayment(new BigDecimal("250.00")))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("overpayment");
    }

    @Test
    void partialPaymentKeepsTheInvoiceOpen() {
        invoice.addLine("Room", new BigDecimal("1"), new BigDecimal("200.00"));

        invoice.registerPayment(new BigDecimal("50.00"));

        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.OPEN);
        assertThat(invoice.balance()).isEqualByComparingTo("150.00");
    }

    @Test
    void issuedInvoiceCannotGainLines() {
        invoice.markIssued(Instant.now());

        assertThatThrownBy(() -> invoice.addLine("Late fee", BigDecimal.ONE, BigDecimal.TEN))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("invoice-not-editable");
    }
}
