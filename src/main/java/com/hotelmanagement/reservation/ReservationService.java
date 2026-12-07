package com.hotelmanagement.reservation;

import com.hotelmanagement.common.EntityLookup;
import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.config.AppProperties;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.exception.ResourceNotFoundException;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.guest.GuestRepository;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomRepository;
import com.hotelmanagement.room.RoomSpecifications;
import com.hotelmanagement.room.RoomStatus;
import com.hotelmanagement.room.RoomType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Booking use cases: availability, create, confirm, check-in/out, cancel. */
@Service
@Transactional(readOnly = true)
public class ReservationService {

    /** Reservation id that never exists; used where "ignore this one" means nothing. */
    private static final long NO_IGNORE_ID = -1L;

    /** Statuses that block a room for their dates. */
    private static final Set<ReservationStatus> BLOCKING = EnumSet.of(
            ReservationStatus.PENDING, ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN);

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final AppProperties properties;
    private final Clock clock;

    public ReservationService(
            ReservationRepository reservationRepository,
            RoomRepository roomRepository,
            GuestRepository guestRepository,
            AppProperties properties,
            Clock clock) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.guestRepository = guestRepository;
        this.properties = properties;
        this.clock = clock;
    }

    /** Bookable rooms for a range, cheapest first. */
    public List<AvailabilityResponse> availability(LocalDate checkIn, LocalDate checkOut, RoomType type, int guests) {
        validateStay(checkIn, checkOut);
        int nights = nights(checkIn, checkOut);

        Specification<Room> specification = Specification.allOf(
                RoomSpecifications.hasStatus(RoomStatus.AVAILABLE),
                RoomSpecifications.hasType(type));
        List<Room> candidates = roomRepository.findAll(specification).stream()
                .filter(room -> guests <= 0 || room.getType().maxOccupancy() >= guests)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Long> occupied = reservationRepository.findOccupiedRoomIds(
                candidates.stream().map(Room::getId).toList(), checkIn, checkOut, BLOCKING);

        return candidates.stream()
                .filter(room -> !occupied.contains(room.getId()))
                .map(room -> {
                    BigDecimal total = room.getNightlyRate().multiply(BigDecimal.valueOf(nights));
                    return new AvailabilityResponse(
                            room.getId(), room.getNumber(), room.getType(), room.getType().maxOccupancy(),
                            room.getNightlyRate(), total, properties.booking().currency(),
                            checkIn, checkOut, nights);
                })
                .sorted(Comparator.comparing(AvailabilityResponse::totalAmount))
                .toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public ReservationResponse create(ReservationRequest request) {
        validateStay(request.checkIn(), request.checkOut());

        // Row lock first: serialises concurrent bookings of the same room (see assertNoOverlap).
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> ResourceNotFoundException.of("Room", request.roomId()));
        Guest guest = EntityLookup.require(guestRepository, request.guestId(), "Guest");

        if (!room.isBookable()) {
            throw new BusinessRuleException("room-not-bookable",
                    "Room %s is %s".formatted(room.getNumber(), room.getStatus()));
        }
        if (request.guestCount() > room.getType().maxOccupancy()) {
            throw new BusinessRuleException("over-occupancy",
                    "Room %s holds at most %d guests".formatted(room.getNumber(), room.getType().maxOccupancy()));
        }
        assertNoOverlap(room.getId(), request.checkIn(), request.checkOut());

        int nights = nights(request.checkIn(), request.checkOut());
        BigDecimal roomTotal = room.getNightlyRate().multiply(BigDecimal.valueOf(nights));
        BigDecimal tax = roomTotal.multiply(properties.booking().taxRate()).setScale(2, RoundingMode.HALF_UP);

        Reservation reservation = new Reservation(
                room, guest, request.checkIn(), request.checkOut(), request.guestCount(),
                room.getNightlyRate(), roomTotal, tax, properties.booking().currency(),
                clock.instant().plus(properties.booking().holdMinutes(), ChronoUnit.MINUTES));
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    public ReservationResponse get(Long id) {
        return ReservationResponse.from(load(id));
    }

    public PageResponse<ReservationResponse> byGuest(Long guestId, Pageable pageable) {
        return PageResponse.from(reservationRepository.findByGuestId(guestId, pageable), ReservationResponse::from);
    }

    public PageResponse<ReservationResponse> byRoom(Long roomId, Pageable pageable) {
        return PageResponse.from(reservationRepository.findByRoomId(roomId, pageable), ReservationResponse::from);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public ReservationResponse confirm(Long id) {
        Reservation reservation = load(id);
        reservation.confirm();
        return ReservationResponse.from(reservation);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public ReservationResponse checkIn(Long id) {
        Reservation reservation = load(id);
        reservation.checkIn(LocalDate.now(clock));
        reservation.getRoom().changeStatus(RoomStatus.OCCUPIED);
        return ReservationResponse.from(reservation);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public ReservationResponse checkOut(Long id) {
        Reservation reservation = load(id);
        reservation.checkOut();
        reservation.getRoom().changeStatus(RoomStatus.AVAILABLE);
        return ReservationResponse.from(reservation);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public ReservationResponse cancel(Long id) {
        Reservation reservation = load(id);
        reservation.cancel();
        return ReservationResponse.from(reservation);
    }

    /**
     * Guards the double-booking rule. The pessimistic lock on the room row serialises concurrent
     * creates for the same room; the database cannot express "no overlapping ranges" portably, so
     * the check lives here.
     */
    private void assertNoOverlap(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        long overlapping = reservationRepository.countOverlapping(roomId, checkIn, checkOut, NO_IGNORE_ID, BLOCKING);
        if (overlapping > 0) {
            throw new BusinessRuleException("room-double-booked",
                    "Room is already booked for part of %s to %s".formatted(checkIn, checkOut));
        }
    }

    private Reservation load(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Reservation", id));
    }

    private void validateStay(LocalDate checkIn, LocalDate checkOut) {
        LocalDate today = LocalDate.now(clock);
        if (checkIn.isBefore(today)) {
            throw new BusinessRuleException("check-in-in-past", "Check-in cannot be before " + today);
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessRuleException("empty-stay", "Check-out must be after check-in");
        }
        int nights = nights(checkIn, checkOut);
        if (nights > properties.booking().maxNights()) {
            throw new BusinessRuleException("stay-too-long",
                    "A stay may not exceed %d nights".formatted(properties.booking().maxNights()));
        }
        if (checkIn.isAfter(today.plusDays(properties.booking().maxDaysInAdvance()))) {
            throw new BusinessRuleException("too-far-ahead",
                    "Reservations open %d days ahead".formatted(properties.booking().maxDaysInAdvance()));
        }
    }

    private static int nights(LocalDate checkIn, LocalDate checkOut) {
        return (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
    }
}
