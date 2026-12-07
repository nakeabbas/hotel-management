package com.hotelmanagement.reservation;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ReservationResponse(
        Long id,
        Long roomId,
        String roomNumber,
        Long guestId,
        String guestName,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        int guestCount,
        ReservationStatus status,
        BigDecimal nightlyRate,
        BigDecimal totalAmount,
        BigDecimal taxAmount,
        BigDecimal grandTotal,
        String currency,
        Instant holdExpiresAt,
        String notes) {

    /** Must be called inside the transaction: it reads the lazy room and guest. */
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getRoom().getId(),
                reservation.getRoom().getNumber(),
                reservation.getGuest().getId(),
                reservation.getGuest().fullName(),
                reservation.getCheckIn(),
                reservation.getCheckOut(),
                reservation.nights(),
                reservation.getGuestCount(),
                reservation.getStatus(),
                reservation.getNightlyRate(),
                reservation.getTotalAmount(),
                reservation.getTaxAmount(),
                reservation.getTotalAmount().add(reservation.getTaxAmount()),
                reservation.getCurrency(),
                reservation.getHoldExpiresAt(),
                reservation.getNotes());
    }
}
