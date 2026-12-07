package com.hotelmanagement.billing;

import com.hotelmanagement.billing.BillingDtos.CreateInvoiceRequest;
import com.hotelmanagement.billing.BillingDtos.InvoiceResponse;
import com.hotelmanagement.billing.BillingDtos.PaymentRequest;
import com.hotelmanagement.common.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@Tag(name = "Billing")
@RestController
@RequestMapping("/api/v1/invoices")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping
    public PageResponse<InvoiceResponse> list(
            @RequestParam(required = false) InvoiceStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return billingService.list(status, pageable);
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@PathVariable Long id) {
        return billingService.get(id);
    }

    @GetMapping("/by-reservation/{reservationId}")
    public InvoiceResponse byReservation(@PathVariable Long reservationId) {
        return billingService.byReservation(reservationId);
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> create(
            @Valid @RequestBody CreateInvoiceRequest request, UriComponentsBuilder uriBuilder) {
        InvoiceResponse created = billingService.createInvoice(request);
        URI location = uriBuilder.path("/api/v1/invoices/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/payments")
    public InvoiceResponse pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return billingService.registerPayment(id, request);
    }

    @PostMapping("/{id}/void")
    public InvoiceResponse voidInvoice(@PathVariable Long id) {
        return billingService.voidInvoice(id);
    }
}
