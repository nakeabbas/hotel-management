package com.hotelmanagement.housekeeping;

import java.time.LocalDate;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {

    Page<HousekeepingTask> findByStatusIn(Collection<HousekeepingTaskStatus> statuses, Pageable pageable);

    Page<HousekeepingTask> findByScheduledFor(LocalDate scheduledFor, Pageable pageable);

    Page<HousekeepingTask> findByScheduledForAndStatusIn(
            LocalDate scheduledFor, Collection<HousekeepingTaskStatus> statuses, Pageable pageable);
}
