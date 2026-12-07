package com.hotelmanagement.room;

/**
 * Physical state of a room. Whether a room is <em>bookable</em> for given dates is not a status:
 * it is derived from reservations, so the two facts never contradict each other.
 */
public enum RoomStatus {
    /** Free and clean, ready to sell. */
    AVAILABLE,
    OCCUPIED,
    /** Being cleaned or maintained; not sellable. */
    OUT_OF_SERVICE
}
