package com.hotelmanagement.housekeeping;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Payloads and responses for housekeeping. */
public final class HousekeepingDtos {

    private HousekeepingDtos() {
    }

    public record CreateTaskRequest(
            @NotNull Long roomId,
            @NotNull LocalDate scheduledFor,
            @Size(max = 100) String assignedTo,
            @Size(max = 500) String notes) {
    }

    public record AssignRequest(@Size(max = 100) String assignedTo) {
    }

    public record CompleteRequest(@Size(max = 500) String notes) {
    }

    public record TaskResponse(
            Long id,
            Long roomId,
            String roomNumber,
            LocalDate scheduledFor,
            HousekeepingTaskStatus status,
            String assignedTo,
            String notes) {

        public static TaskResponse from(HousekeepingTask task) {
            return new TaskResponse(
                    task.getId(),
                    task.getRoom().getId(),
                    task.getRoom().getNumber(),
                    task.getScheduledFor(),
                    task.getStatus(),
                    task.getAssignedTo(),
                    task.getNotes());
        }
    }
}
