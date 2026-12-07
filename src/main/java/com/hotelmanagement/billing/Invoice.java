package com.hotelmanagement.billing;

import com.hotelmanagement.common.BaseEntity;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.reservation.Reservation;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The bill for one reservation. Lines are added once, before the invoice is issued. */
@Getter
@Entity
@Table(name = "invoice",
        uniqueConstraints = @UniqueConstraint(name = "uk_invoice_reservation", columnNames = "reservation_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invoice extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 30)
    private String invoiceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceLine> lines = new ArrayList<>();

    public Invoice(Reservation reservation, String invoiceNumber, String currency) {
        this.reservation = reservation;
        this.invoiceNumber = invoiceNumber;
        this.currency = currency;
        this.status = InvoiceStatus.OPEN;
    }

    /** Adds a line and keeps the invoice total in step with its lines. */
    public void addLine(String description, BigDecimal quantity, BigDecimal unitPrice) {
        if (status != InvoiceStatus.OPEN || issuedAt != null) {
            throw new BusinessRuleException("invoice-not-editable",
                    "A %s invoice cannot be changed".formatted(issuedAt != null ? "issued" : status));
        }
        InvoiceLine line = new InvoiceLine(this, description, quantity, unitPrice);
        lines.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    public void registerPayment(BigDecimal amount) {
        if (status != InvoiceStatus.OPEN) {
            throw new BusinessRuleException("invoice-not-payable", "Invoice is %s".formatted(status));
        }
        if (amount.signum() <= 0) {
            throw new BusinessRuleException("invalid-amount", "Payment must be positive");
        }
        paidAmount = paidAmount.add(amount);
        if (paidAmount.compareTo(totalAmount) > 0) {
            throw new BusinessRuleException("overpayment",
                    "Payment exceeds the outstanding balance of %s".formatted(balance()));
        }
        if (paidAmount.compareTo(totalAmount) == 0) {
            status = InvoiceStatus.PAID;
        }
    }

    public BigDecimal balance() {
        return totalAmount.subtract(paidAmount);
    }

    public void voidInvoice() {
        if (status == InvoiceStatus.PAID) {
            throw new BusinessRuleException("invoice-paid", "A paid invoice cannot be voided; refund it instead");
        }
        this.status = InvoiceStatus.VOID;
    }

    /** Called once, when the invoice is handed to the guest. */
    public void markIssued(Instant when) {
        if (issuedAt != null) {
            throw new BusinessRuleException("already-issued", "Invoice was already issued");
        }
        this.issuedAt = when;
    }
}
