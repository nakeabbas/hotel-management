package com.hotelmanagement.room;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RoomTest {

    @Test
    void newRoomIsAvailableAndBookable() {
        Room room = new Room("101", 1, RoomType.SINGLE, new BigDecimal("80.00"));

        assertThat(room.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(room.isBookable()).isTrue();
    }

    @Test
    void outOfServiceRoomIsNotBookable() {
        Room room = new Room("101", 1, RoomType.SINGLE, new BigDecimal("80.00"));

        room.changeStatus(RoomStatus.OUT_OF_SERVICE);

        assertThat(room.isBookable()).isFalse();
    }
}
