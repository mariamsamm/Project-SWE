package com.eventsapp.common.exception;

/** The request is valid but not allowed right now (event is full, already registered...). HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
