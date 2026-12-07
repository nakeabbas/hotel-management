package com.hotelmanagement.room;

import java.math.BigDecimal;

/** A sellable category of room (Standard, Deluxe, Suite...). */
public enum RoomType {
    SINGLE(1, 1, new BigDecimal("80.00")),
    DOUBLE(2, 2, new BigDecimal("120.00")),
    TWIN(2, 2, new BigDecimal("125.00")),
    SUITE(3, 4, new BigDecimal("260.00")),
    FAMILY(4, 5, new BigDecimal("300.00"));

    private final int baseOccupancy;
    private final int maxOccupancy;
    private final BigDecimal defaultNightlyRate;

    RoomType(int baseOccupancy, int maxOccupancy, BigDecimal defaultNightlyRate) {
        this.baseOccupancy = baseOccupancy;
        this.maxOccupancy = maxOccupancy;
        this.defaultNightlyRate = defaultNightlyRate;
    }

    public int baseOccupancy() {
        return baseOccupancy;
    }

    public int maxOccupancy() {
        return maxOccupancy;
    }

    public BigDecimal defaultNightlyRate() {
        return defaultNightlyRate;
    }
}
