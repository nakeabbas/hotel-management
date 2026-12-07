package com.hotelmanagement.dashboard;

import java.time.LocalDate;

public record DashboardResponse(
        LocalDate asOf,
        long totalRooms,
        long sellableRooms,
        long occupiedRooms,
        long outOfServiceRooms,
        double occupancyRate) {
}
