package com.hotelmanagement.reservation;

import com.hotelmanagement.common.BaseEntity;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.guest.Guest;
import com.hotelmanagement.room.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A stay of a guest in one room.
 * <p>
 * The date range is half-open: {@code [checkIn, checkOut)}. A guest checking out on the 5th frees
 * the room for a guest checking in on the 5th, so overlap is {@code existing.checkIn < new.checkOut
 * AND existing.checkOut > new.checkIn} (never {@code <=}/{@code >=}).
 */
@Getter
@Entity
@Table(name = "reservation")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private Guest guest;

    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;

    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;

    @Column(name = "guest_count", nullable = false)
    private int guestCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "nightly_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal nightlyRate;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    /** Set while the reservation is PENDING; the hold expires at this instant. */
    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(length = 500)
    private String notes;

    public Reservation(
            Room room, Guest guest, LocalDate checkIn, LocalDate checkOut, int guestCount,
            BigDecimal nightlyRate, BigDecimal totalAmount, BigDecimal taxAmount, String currency,
            Instant holdExpiresAt) {
        this.room = room;
        this.guest = guest;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guestCount = guestCount;
        this.nightlyRate = nightlyRate;
        this.totalAmount = totalAmount;
        this.taxAmount = taxAmount;
        this.currency = currency;
        this.status = ReservationStatus.PENDING;
        this.holdExpiresAt = holdExpiresAt;
    }

    public int nights() {
        return (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
    }

    public void confirm() {
        requireStatus(ReservationStatus.PENDING, "confirm");
        this.status = ReservationStatus.CONFIRMED;
        this.holdExpiresAt = null;
    }

    public void checkIn(LocalDate today) {
        requireStatus(ReservationStatus.CONFIRMED, "check in");
        if (today.isBefore(checkIn)) {
            throw new BusinessRuleException("too-early", "Check-in opens on " + checkIn);
        }
        if (today.isAfter(checkOut)) {
            throw new BusinessRuleException("stay-over", "The reservation already ended on " + checkOut);
        }
        this.status = ReservationStatus.CHECKED_IN;
    }

    public void checkOut() {
        requireStatus(ReservationStatus.CHECKED_IN, "check out");
        this.status = ReservationStatus.CHECKED_OUT;
    }

    public void cancel() {
        if (status == ReservationStatus.CHECKED_IN || status == ReservationStatus.CHECKED_OUT) {
            throw new BusinessRuleException("not-cancellable",
                    "A reservation that is already checked in or out cannot be cancelled");
        }
        this.status = ReservationStatus.CANCELLED;
        this.holdExpiresAt = null;
    }

    /** Called by the expiry job; idempotent. */
    public void expireHold() {
        if (status == ReservationStatus.PENDING) {
            this.status = ReservationStatus.NO_SHOW;
            this.holdExpiresAt = null;
        }
    }

    /** Cancelled, checked-out and no-show reservations no longer block the room. */
    public boolean occupiesRoom() {
        return status == ReservationStatus.PENDING
                || status == ReservationStatus.CONFIRMED
                || status == ReservationStatus.CHECKED_IN;
    }

    private void requireStatus(ReservationStatus expected, String action) {
        if (status != expected) {
            throw new BusinessRuleException("invalid-transition",
                    "Cannot %s a reservation in status %s".formatted(action, status));
        }
    }
}
