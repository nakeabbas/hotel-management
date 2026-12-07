package com.hotelmanagement.reservation;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * Overlapping stays for a room, ignoring one reservation (the one being updated).
     * Half-open range: {@code existing.checkIn < newCheckOut AND existing.checkOut > newCheckIn}.
     * <p>
     * {@code status IN :blocking} rather than {@code status <> 'CANCELLED'}: adding a new
     * non-blocking status later cannot silently start blocking rooms.
     */
    @Query("""
            select count(r) from Reservation r
            where r.room.id = :roomId
              and r.id <> :ignoreId
              and r.status in :blocking
              and r.checkIn < :checkOut
              and r.checkOut > :checkIn
            """)
    long countOverlapping(
            @Param("roomId") Long roomId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("ignoreId") Long ignoreId,
            @Param("blocking") Collection<ReservationStatus> blocking);

    /** Same overlap test across several rooms, used to find bookable rooms in one query. */
    @Query("""
            select r.room.id from Reservation r
            where r.room.id in :roomIds
              and r.status in :blocking
              and r.checkIn < :checkOut
              and r.checkOut > :checkIn
            """)
    List<Long> findOccupiedRoomIds(
            @Param("roomIds") Collection<Long> roomIds,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("blocking") Collection<ReservationStatus> blocking);

    Page<Reservation> findByGuestId(Long guestId, Pageable pageable);

    Page<Reservation> findByRoomId(Long roomId, Pageable pageable);

    /** Property-path derivation would split {@code checkIn} at the capital I; the query is explicit. */
    @Query("select count(r) from Reservation r where r.checkIn = :checkIn and r.status in :statuses")
    long countArrivals(@Param("checkIn") LocalDate checkIn, @Param("statuses") Collection<ReservationStatus> statuses);

    List<Reservation> findByStatusAndHoldExpiresAtBefore(ReservationStatus status, Instant cutoff);
}
