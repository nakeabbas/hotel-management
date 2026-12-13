package com.hotelmanagement.room;

import com.hotelmanagement.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/** A physical room. Soft-deleted so historical reservations keep a valid reference. */
@Getter
@Entity
@Table(name = "room", uniqueConstraints = @UniqueConstraint(name = "uk_room_number", columnNames = "number"))
@SQLDelete(sql = "UPDATE room SET deleted = true, version = version + 1 WHERE version = ? AND id = ?")
@SQLRestriction("deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Room extends BaseEntity {

    /** Human-readable room number, e.g. {@code 101}. */
    @Column(nullable = false, length = 10)
    private String number;

    @Column(nullable = false)
    private int floor;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 20)
    private RoomType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status;

    @Column(name = "nightly_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal nightlyRate;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private boolean deleted = false;

    public Room(String number, int floor, RoomType type, BigDecimal nightlyRate) {
        this.number = number;
        this.floor = floor;
        this.type = type;
        this.nightlyRate = nightlyRate;
        this.status = RoomStatus.AVAILABLE;
    }

    /** Applies the mutable part of an update. Keeps invariants in one place. */
    public void updateDetails(int floor, RoomType type, BigDecimal nightlyRate, String notes) {
        this.floor = floor;
        this.type = type;
        this.nightlyRate = nightlyRate;
        this.notes = notes;
    }

    public void changeStatus(RoomStatus status) {
        this.status = status;
    }

    public boolean isBookable() {
        return status == RoomStatus.AVAILABLE;
    }
}
