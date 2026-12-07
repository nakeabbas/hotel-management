package com.hotelmanagement.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotelmanagement.config.AppProperties;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.guest.GuestRepository;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomRepository;
import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Service rules, with repositories mocked. */
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);
    private static final Clock FIXED = Clock.fixed(Instant.parse("2026-03-01T09:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private GuestRepository guestRepository;

    private ReservationService service;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(
                new AppProperties.Security("0123456789012345678901234567890123456789",
                        java.time.Duration.ofHours(8), "test",
                        new AppProperties.BootstrapAdmin(false, null, null, null)),
                new AppProperties.Booking(30, 365, 30, new BigDecimal("0.16"), "USD"),
                new AppProperties.Cors(java.util.List.of()));
        service = new ReservationService(reservationRepository, roomRepository, guestRepository, properties, FIXED);
    }

    @Test
    void rejectsCheckOutBeforeCheckIn() {
        var request = new ReservationRequest(1L, 1L, TODAY.plusDays(5), TODAY.plusDays(2), 1, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Check-out must be after check-in");
        verify(roomRepository, never()).findByIdForUpdate(anyLong());
    }

    @Test
    void rejectsCheckInInThePast() {
        var request = new ReservationRequest(1L, 1L, TODAY.minusDays(1), TODAY.plusDays(2), 1, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("check-in-in-past");
    }

    @Test
    void rejectsStayLongerThanTheLimit() {
        var request = new ReservationRequest(1L, 1L, TODAY, TODAY.plusDays(31), 1, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("stay-too-long");
    }

    @Test
    void rejectsDoubleBooking() {
        Room room = new Room("101", 1, RoomType.DOUBLE, new BigDecimal("120.00"));
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(guestRepository.findById(1L)).thenReturn(Optional.of(
                new Guest("Ada", "Lovelace", "ada@example.com", null, null, null)));
        when(reservationRepository.countOverlapping(eq(room.getId()), any(), any(), anyLong(), any()))
                .thenReturn(1L);

        var request = new ReservationRequest(1L, 1L, TODAY, TODAY.plusDays(3), 2, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("room-double-booked");
    }

    @Test
    void rejectsMoreGuestsThanTheRoomHolds() {
        Room room = new Room("101", 1, RoomType.SINGLE, new BigDecimal("80.00"));
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(guestRepository.findById(1L)).thenReturn(Optional.of(
                new Guest("Ada", "Lovelace", "ada@example.com", null, null, null)));

        var request = new ReservationRequest(1L, 1L, TODAY, TODAY.plusDays(3), 2, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(ex -> ((BusinessRuleException) ex).getRule())
                .isEqualTo("over-occupancy");
    }

    @Test
    void computesRoomTotalAndTax() {
        Room room = new Room("101", 1, RoomType.DOUBLE, new BigDecimal("120.00"));
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(guestRepository.findById(1L)).thenReturn(Optional.of(
                new Guest("Ada", "Lovelace", "ada@example.com", null, null, null)));
        when(reservationRepository.countOverlapping(eq(room.getId()), any(), any(), anyLong(), any())).thenReturn(0L);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(call -> call.getArgument(0));

        service.create(new ReservationRequest(1L, 1L, TODAY, TODAY.plusDays(3), 2, null));

        ArgumentCaptor<Reservation> saved = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(saved.capture());
        assertThat(saved.getValue().getTotalAmount()).isEqualByComparingTo("360.00");
        assertThat(saved.getValue().getTaxAmount()).isEqualByComparingTo("57.60");
        assertThat(saved.getValue().getHoldExpiresAt()).isEqualTo(FIXED.instant().plusSeconds(30 * 60));
    }
}
