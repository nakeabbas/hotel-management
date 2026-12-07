package com.hotelmanagement.billing;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByReservationId(Long reservationId);

    boolean existsByReservationId(Long reservationId);

    Page<Invoice> findByStatus(InvoiceStatus status, Pageable pageable);
}
