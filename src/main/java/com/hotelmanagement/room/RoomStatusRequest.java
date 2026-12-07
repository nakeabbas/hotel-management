package com.hotelmanagement.room;

import jakarta.validation.constraints.NotNull;

/** Payload for changing a room's physical status. */
public record RoomStatusRequest(@NotNull RoomStatus status) {
}
