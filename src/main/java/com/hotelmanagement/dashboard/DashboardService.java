package com.hotelmanagement.dashboard;

import com.hotelmanagement.reservation.ReservationRepository;
import com.hotelmanagement.reservation.ReservationStatus;
import com.hotelmanagement.room.RoomRepository;
import com.hotelmanagement.room.RoomStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only figures for the front desk and management dashboards. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    public DashboardService(
            RoomRepository roomRepository, ReservationRepository reservationRepository, Clock clock) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    public DashboardResponse occupancy() {
        long total = roomRepository.count();
        long outOfService = roomRepository.countByStatus(RoomStatus.OUT_OF_SERVICE);
        long sellable = total - outOfService;
        long occupied = roomRepository.countByStatus(RoomStatus.OCCUPIED);
        double rate = sellable == 0 ? 0.0 : (double) occupied / sellable;
        return new DashboardResponse(LocalDate.now(clock), total, sellable, occupied, outOfService, rate);
    }

    public long arrivalsToday() {
        return reservationRepository.countArrivals(
                LocalDate.now(clock),
                EnumSet.of(ReservationStatus.CONFIRMED, ReservationStatus.PENDING));
    }
}
