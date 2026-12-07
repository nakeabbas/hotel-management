package com.hotelmanagement.reservation;

import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.time.LocalDate;

/** One bookable room for a date range, with the price that would be charged. */
public record AvailabilityResponse(
        Long roomId,
        String roomNumber,
        RoomType type,
        int maxOccupancy,
        BigDecimal nightlyRate,
        BigDecimal totalAmount,
        String currency,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights) {
}
