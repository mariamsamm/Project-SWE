package com.eventsapp.common.exception;

/** The user exists but may not do this (wrong role, deactivated account). HTTP 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
