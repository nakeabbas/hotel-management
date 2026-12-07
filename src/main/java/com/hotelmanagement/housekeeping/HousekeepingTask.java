package com.hotelmanagement.housekeeping;

import com.hotelmanagement.common.BaseEntity;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.room.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A cleaning or maintenance job for a room. */
@Getter
@Entity
@Table(name = "housekeeping_task")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HousekeepingTask extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "scheduled_for", nullable = false)
    private LocalDate scheduledFor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HousekeepingTaskStatus status;

    @Column(name = "assigned_to", length = 100)
    private String assignedTo;

    @Column(length = 500)
    private String notes;

    public HousekeepingTask(Room room, LocalDate scheduledFor, String assignedTo, String notes) {
        this.room = room;
        this.scheduledFor = scheduledFor;
        this.status = HousekeepingTaskStatus.PENDING;
        this.assignedTo = assignedTo;
        this.notes = notes;
    }

    public void assign(String assignedTo) {
        this.assignedTo = assignedTo;
    }

    public void start() {
        require(HousekeepingTaskStatus.PENDING, "start");
        this.status = HousekeepingTaskStatus.IN_PROGRESS;
    }

    public void complete(String notes) {
        require(HousekeepingTaskStatus.IN_PROGRESS, "complete");
        this.status = HousekeepingTaskStatus.DONE;
        this.notes = notes;
    }

    public void skip(String reason) {
        if (status == HousekeepingTaskStatus.DONE) {
            throw new BusinessRuleException("already-done", "A completed task cannot be skipped");
        }
        this.status = HousekeepingTaskStatus.SKIPPED;
        this.notes = reason;
    }

    private void require(HousekeepingTaskStatus expected, String action) {
        if (status != expected) {
            throw new BusinessRuleException("invalid-transition",
                    "Cannot %s a task in status %s".formatted(action, status));
        }
    }
}
