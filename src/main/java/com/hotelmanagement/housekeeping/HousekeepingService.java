package com.hotelmanagement.housekeeping;

import com.hotelmanagement.common.EntityLookup;
import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.exception.ResourceNotFoundException;
import com.hotelmanagement.housekeeping.HousekeepingDtos.AssignRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.CompleteRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.CreateTaskRequest;
import com.hotelmanagement.housekeeping.HousekeepingDtos.TaskResponse;
import com.hotelmanagement.room.Room;
import com.hotelmanagement.room.RoomRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HousekeepingService {

    private static final Collection<HousekeepingTaskStatus> OPEN_TASKS =
            EnumSet.of(HousekeepingTaskStatus.PENDING, HousekeepingTaskStatus.IN_PROGRESS);

    private final HousekeepingTaskRepository repository;
    private final RoomRepository roomRepository;

    public HousekeepingService(HousekeepingTaskRepository repository, RoomRepository roomRepository) {
        this.repository = repository;
        this.roomRepository = roomRepository;
    }

    public PageResponse<TaskResponse> list(LocalDate scheduledFor, HousekeepingTaskStatus status, Pageable pageable) {
        var page = (scheduledFor != null && status != null)
                ? repository.findByScheduledForAndStatusIn(scheduledFor, EnumSet.of(status), pageable)
                : scheduledFor != null
                        ? repository.findByScheduledFor(scheduledFor, pageable)
                        : status != null
                                ? repository.findByStatusIn(EnumSet.of(status), pageable)
                                : repository.findAll(pageable);
        return PageResponse.from(page, TaskResponse::from);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HOUSEKEEPING')")
    @Transactional
    public TaskResponse create(CreateTaskRequest request) {
        Room room = EntityLookup.require(roomRepository, request.roomId(), "Room");
        HousekeepingTask task =
                new HousekeepingTask(room, request.scheduledFor(), request.assignedTo(), request.notes());
        return TaskResponse.from(repository.save(task));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HOUSEKEEPING')")
    @Transactional
    public TaskResponse assign(Long id, AssignRequest request) {
        HousekeepingTask task = load(id);
        task.assign(request.assignedTo());
        return TaskResponse.from(task);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HOUSEKEEPING')")
    @Transactional
    public TaskResponse start(Long id) {
        HousekeepingTask task = load(id);
        task.start();
        return TaskResponse.from(task);
    }

    /** Marks the task done. It does not touch the room's status: reception decides when it is sellable. */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'HOUSEKEEPING')")
    @Transactional
    public TaskResponse complete(Long id, CompleteRequest request) {
        HousekeepingTask task = load(id);
        task.complete(request.notes());
        return TaskResponse.from(task);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional
    public TaskResponse skip(Long id, CompleteRequest request) {
        HousekeepingTask task = load(id);
        task.skip(request.notes());
        return TaskResponse.from(task);
    }

    /** Every task still to be done, oldest first: the housekeeping board. */
    public PageResponse<TaskResponse> openTasks(Pageable pageable) {
        return PageResponse.from(repository.findByStatusIn(OPEN_TASKS, pageable), TaskResponse::from);
    }

    private HousekeepingTask load(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Housekeeping task", id));
    }
}
