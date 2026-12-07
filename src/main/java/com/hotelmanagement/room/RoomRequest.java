package com.hotelmanagement.room;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Create/update payload for a room. Records are immutable, so validation cannot be bypassed by setters. */
public record RoomRequest(
        @Schema(example = "101")
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{1,10}$", message = "must be 1-10 letters, digits or dashes")
        String number,

        @Schema(example = "1")
        @Min(0) @Max(200) int floor,

        @NotNull RoomType type,

        @Schema(example = "150.00")
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal nightlyRate,

        @Size(max = 500) String notes) {
}
