package com.hotelmanagement.reservation;

import com.hotelmanagement.config.AppProperties;
import java.time.Clock;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Releases rooms held by reservations that were never confirmed.
 * <p>
 * Runs on every instance. It is safe because {@link Reservation#expireHold()} is idempotent and the
 * update is guarded by the row's {@code @Version}; a second instance simply finds nothing left to do.
 * For a single-runner cluster, add ShedLock.
 */
@Slf4j
@Component
public class ReservationExpiryJob {

    private final ReservationRepository repository;
    private final Clock clock;
    private final AppProperties properties;

    public ReservationExpiryJob(ReservationRepository repository, Clock clock, AppProperties properties) {
        this.repository = repository;
        this.clock = clock;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.booking.expiry-scan-interval:PT5M}")
    @Transactional
    public void expireHolds() {
        List<Reservation> expired = repository.findByStatusAndHoldExpiresAtBefore(
                ReservationStatus.PENDING, clock.instant());
        if (expired.isEmpty()) {
            return;
        }
        expired.forEach(Reservation::expireHold);
        log.info("Expired {} unconfirmed reservation(s) after {} minute hold",
                expired.size(), properties.booking().holdMinutes());
    }
}
