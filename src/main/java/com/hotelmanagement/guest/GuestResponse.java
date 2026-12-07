package com.hotelmanagement.guest;

public record GuestResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String nationality,
        String idDocument) {

    public static GuestResponse from(Guest guest) {
        return new GuestResponse(
                guest.getId(),
                guest.getFirstName(),
                guest.getLastName(),
                guest.getEmail(),
                guest.getPhone(),
                guest.getNationality(),
                guest.getIdDocument());
    }
}
