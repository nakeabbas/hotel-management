package com.hotelmanagement.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pure unit tests: no Spring, no database. */
class ReservationTest {

    private Reservation reservation;
    private final LocalDate checkIn = LocalDate.of(2026, 3, 10);
    private final LocalDate checkOut = LocalDate.of(2026, 3, 13);

    @BeforeEach
    void setUp() {
        Room room = new Room("101", 1, RoomType.DOUBLE, new BigDecimal("120.00"));
        Guest guest = new Guest("Ada", "Lovelace", "ada@example.com", null, null, null);
        reservation = new Reservation(room, guest, checkIn, checkOut, 2,
                new BigDecimal("120.00"), new BigDecimal("360.00"), new BigDecimal("57.60"), "USD",
                Instant.parse("2026-03-01T10:00:00Z"));
    }

    @Test
    @DisplayName("nights are counted from check-in to check-out, excluding the last day")
    void countsNights() {
        assertThat(reservation.nights()).isEqualTo(3);
    }

    @Test
    @DisplayName("a new reservation is PENDING and blocks its room")
    void startsPending() {
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.PENDING);
        assertThat(reservation.occupiesRoom()).isTrue();
    }

    @Test
    void confirmClearsTheHold() {
        reservation.confirm();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.getHoldExpiresAt()).isNull();
    }

    @Test
    void cannotCheckInWithoutConfirmation() {
        assertThatThrownBy(() -> reservation.checkIn(checkIn))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING");
    }

    @Test
    void cannotCheckInBeforeTheArrivalDate() {
        reservation.confirm();

        assertThatThrownBy(() -> reservation.checkIn(checkIn.minusDays(1)))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("too-early");
    }

    @Test
    void cannotCancelAStayInProgress() {
        reservation.confirm();
        reservation.checkIn(checkIn);

        assertThatThrownBy(reservation::cancel)
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("not-cancellable");
    }

    @Test
    void cancelledReservationStopsBlockingTheRoom() {
        reservation.cancel();

        assertThat(reservation.occupiesRoom()).isFalse();
    }

    @Test
    void expiryOnlyTouchesPendingReservations() {
        reservation.confirm();
        reservation.expireHold();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }
}
