package com.hotelmanagement.reservation;

/** Lifecycle of a reservation. Transitions are enforced in {@link Reservation}. */
public enum ReservationStatus {
    /** Room is held until the hold window expires. */
    PENDING,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED,
    /** Hold expired or guest did not arrive. */
    NO_SHOW
}
