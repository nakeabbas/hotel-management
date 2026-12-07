package com.hotelmanagement.room;

import java.math.BigDecimal;

public record RoomResponse(
        Long id,
        String number,
        int floor,
        RoomType type,
        RoomStatus status,
        BigDecimal nightlyRate,
        String notes,
        int baseOccupancy,
        int maxOccupancy) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(
                room.getId(),
                room.getNumber(),
                room.getFloor(),
                room.getType(),
                room.getStatus(),
                room.getNightlyRate(),
                room.getNotes(),
                room.getType().baseOccupancy(),
                room.getType().maxOccupancy());
    }
}
