package com.eventsapp.common.exception;

/** Wrong email or password. HTTP 401. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}

