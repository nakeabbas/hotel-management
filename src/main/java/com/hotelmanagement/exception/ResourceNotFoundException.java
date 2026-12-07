package com.hotelmanagement.exception;

/** Thrown when an entity the caller asked for does not exist (HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String entity, Object id) {
        return new ResourceNotFoundException("%s %s was not found".formatted(entity, id));
    }
}
