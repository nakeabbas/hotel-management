package com.hotelmanagement.billing;

import com.hotelmanagement.billing.BillingDtos.CreateInvoiceRequest;
import com.hotelmanagement.billing.BillingDtos.InvoiceResponse;
import com.hotelmanagement.billing.BillingDtos.LineResponse;
import com.hotelmanagement.billing.BillingDtos.PaymentRequest;
import com.hotelmanagement.billing.BillingDtos.PaymentResponse;
import com.hotelmanagement.common.EntityLookup;
import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.exception.ResourceNotFoundException;
import com.hotelmanagement.reservation.Reservation;
import com.hotelmanagement.reservation.ReservationRepository;
import java.time.Clock;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Invoicing and payments. */
@Service
@Transactional(readOnly = true)
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final InvoiceNumberGenerator invoiceNumberGenerator;
    private final Clock clock;

    public BillingService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ReservationRepository reservationRepository,
            InvoiceNumberGenerator invoiceNumberGenerator,
            Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.reservationRepository = reservationRepository;
        this.invoiceNumberGenerator = invoiceNumberGenerator;
        this.clock = clock;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        if (invoiceRepository.existsByReservationId(request.reservationId())) {
            throw new BusinessRuleException("invoice-exists",
                    "Reservation %d already has an invoice".formatted(request.reservationId()));
        }
        Reservation reservation = EntityLookup.require(
                reservationRepository, request.reservationId(), "Reservation");

        Invoice invoice = new Invoice(
                reservation, invoiceNumberGenerator.next(), reservation.getCurrency());
        request.lines().forEach(line ->
                invoice.addLine(line.description(), line.quantity(), line.unitPrice()));
        invoice.markIssued(clock.instant());
        return toResponse(invoiceRepository.save(invoice));
    }

    public InvoiceResponse get(Long id) {
        return toResponse(load(id));
    }

    public InvoiceResponse byReservation(Long reservationId) {
        return invoiceRepository.findByReservationId(reservationId)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.of("Invoice for reservation", reservationId));
    }

    public PageResponse<InvoiceResponse> list(InvoiceStatus status, Pageable pageable) {
        var page = status == null ? invoiceRepository.findAll(pageable) : invoiceRepository.findByStatus(status, pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public InvoiceResponse registerPayment(Long invoiceId, PaymentRequest request) {
        Invoice invoice = load(invoiceId);
        invoice.registerPayment(request.amount());
        paymentRepository.save(new Payment(
                invoice, request.amount(), request.method(), clock.instant(), request.reference()));
        return toResponse(invoice);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional
    public InvoiceResponse voidInvoice(Long invoiceId) {
        Invoice invoice = load(invoiceId);
        invoice.voidInvoice();
        return toResponse(invoice);
    }

    private Invoice load(Long id) {
        return invoiceRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Invoice", id));
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getReservation().getId(),
                invoice.getInvoiceNumber(),
                invoice.getStatus(),
                invoice.getCurrency(),
                invoice.getTotalAmount(),
                invoice.getPaidAmount(),
                invoice.balance(),
                invoice.getIssuedAt(),
                invoice.getLines().stream().map(LineResponse::from).toList(),
                paymentRepository.findByInvoiceId(invoice.getId()).stream().map(PaymentResponse::from).toList());
    }
}
