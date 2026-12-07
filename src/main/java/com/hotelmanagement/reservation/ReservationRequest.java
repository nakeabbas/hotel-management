package com.hotelmanagement.reservation;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Create payload. Cross-field rules (checkOut after checkIn, stay length) are checked in the service. */
public record ReservationRequest(
        @NotNull Long roomId,
        @NotNull Long guestId,
        @NotNull @FutureOrPresent LocalDate checkIn,
        @NotNull @FutureOrPresent LocalDate checkOut,
        @Min(1) @Max(10) int guestCount,
        @Size(max = 500) String notes) {
}
