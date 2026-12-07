package com.hotelmanagement.security;

/** Application roles. Spring Security authorities are {@code ROLE_<name>}. */
public enum Role {
    ADMIN,
    MANAGER,
    RECEPTIONIST,
    HOUSEKEEPING
}
