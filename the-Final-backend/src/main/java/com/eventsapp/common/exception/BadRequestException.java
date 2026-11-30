package com.eventsapp.common.exception;

/** The data sent is not valid. HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
