package com.hotelmanagement.room;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    Optional<Room> findByNumber(String number);

    long countByStatus(RoomStatus status);

    boolean existsByNumber(String number);

    /**
     * Loads a room with a row lock ({@code SELECT ... FOR UPDATE}). Two concurrent booking attempts
     * for the same room then run one after the other, so the overlap check cannot be fooled.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
