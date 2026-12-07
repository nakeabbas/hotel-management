package com.hotelmanagement.exception;

import lombok.Getter;

/**
 * Thrown when the request is well formed but the domain forbids it (HTTP 409),
 * for example an overlapping reservation for the same room.
 */
@Getter
public class BusinessRuleException extends RuntimeException {

    private final String rule;

    public BusinessRuleException(String rule, String message) {
        super(message);
        this.rule = rule;
    }
}
