package com.hotelmanagement.room;

import org.springframework.data.jpa.domain.Specification;

/** Composable filters for the room list. Keeps {@link RoomRepository} free of one method per filter combo. */
public final class RoomSpecifications {

    private RoomSpecifications() {
    }

    public static Specification<Room> hasType(RoomType type) {
        return (root, query, cb) -> type == null ? cb.conjunction() : cb.equal(root.get("type"), type);
    }

    public static Specification<Room> hasStatus(RoomStatus status) {
        return (root, query, cb) -> status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
    }

    public static Specification<Room> onFloor(Integer floor) {
        return (root, query, cb) -> floor == null ? cb.conjunction() : cb.equal(root.get("floor"), floor);
    }
}
