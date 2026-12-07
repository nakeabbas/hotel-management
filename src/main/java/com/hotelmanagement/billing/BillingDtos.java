package com.hotelmanagement.billing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Billing payloads and responses. */
public final class BillingDtos {

    private BillingDtos() {
    }

    public record CreateInvoiceRequest(
            @NotNull Long reservationId,
            @NotEmpty @Valid List<LineRequest> lines) {
    }

    public record LineRequest(
            @NotBlank @Size(max = 200) String description,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal quantity,
            @NotNull @DecimalMin(value = "0.00") @Digits(integer = 10, fraction = 2) BigDecimal unitPrice) {
    }

    public record PaymentRequest(
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotNull PaymentMethod method,
            @Size(max = 100) String reference) {
    }

    public record LineResponse(Long id, String description, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        static LineResponse from(InvoiceLine line) {
            return new LineResponse(line.getId(), line.getDescription(), line.getQuantity(),
                    line.getUnitPrice(), line.getLineTotal());
        }
    }

    public record PaymentResponse(Long id, BigDecimal amount, PaymentMethod method, Instant paidAt, String reference) {
        static PaymentResponse from(Payment payment) {
            return new PaymentResponse(payment.getId(), payment.getAmount(), payment.getMethod(),
                    payment.getPaidAt(), payment.getReference());
        }
    }

    public record InvoiceResponse(
            Long id,
            Long reservationId,
            String invoiceNumber,
            InvoiceStatus status,
            String currency,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal balance,
            Instant issuedAt,
            List<LineResponse> lines,
            List<PaymentResponse> payments) {
    }
}
