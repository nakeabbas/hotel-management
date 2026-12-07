package com.hotelmanagement.room;

import com.hotelmanagement.common.EntityLookup;
import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.exception.BusinessRuleException;
import com.hotelmanagement.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Room catalogue use cases. Read-only by default; writes are explicit. */
@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository repository;

    public RoomService(RoomRepository repository) {
        this.repository = repository;
    }

    public PageResponse<RoomResponse> search(
            RoomType type, RoomStatus status, Integer floor, Pageable pageable) {
        Specification<Room> specification = Specification.allOf(
                RoomSpecifications.hasType(type),
                RoomSpecifications.hasStatus(status),
                RoomSpecifications.onFloor(floor));
        return PageResponse.from(repository.findAll(specification, pageable), RoomResponse::from);
    }

    public RoomResponse get(Long id) {
        return RoomResponse.from(EntityLookup.require(repository, id, "Room"));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional
    public RoomResponse create(RoomRequest request) {
        if (repository.existsByNumber(request.number())) {
            throw new BusinessRuleException("room-number-taken",
                    "Room number %s already exists".formatted(request.number()));
        }
        Room room = new Room(request.number(), request.floor(), request.type(), request.nightlyRate());
        room.updateDetails(request.floor(), request.type(), request.nightlyRate(), request.notes());
        return RoomResponse.from(repository.save(room));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = EntityLookup.require(repository, id, "Room");
        if (!room.getNumber().equals(request.number()) && repository.existsByNumber(request.number())) {
            throw new BusinessRuleException("room-number-taken",
                    "Room number %s already exists".formatted(request.number()));
        }
        // Number is immutable once created: reservations and housekeeping refer to it by id.
        room.updateDetails(request.floor(), request.type(), request.nightlyRate(), request.notes());
        return RoomResponse.from(room);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST', 'HOUSEKEEPING')")
    @Transactional
    public RoomResponse changeStatus(Long id, RoomStatusRequest request) {
        Room room = repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Room", id));
        room.changeStatus(request.status());
        return RoomResponse.from(room);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        Room room = EntityLookup.require(repository, id, "Room");
        repository.delete(room); // soft delete through @SQLDelete
    }
}
