package com.hotelmanagement.guest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GuestRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Email @Size(max = 320) String email,
        @Size(max = 40) @Pattern(regexp = "^[0-9+()\\-\\s]{6,40}$", message = "must be a phone number") String phone,
        @Size(max = 80) String nationality,
        @Size(max = 60) String idDocument) {
}
