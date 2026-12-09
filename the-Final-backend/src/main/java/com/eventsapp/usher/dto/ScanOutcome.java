package com.eventsapp.usher.dto;

import org.springframework.http.HttpStatus;

/** The answers the dashboard can show after a scan, with the HTTP status sent for each one. */
public enum ScanOutcome {
    /** A. The ticket is good: the attendee is now checked in. */
    VALID(HttpStatus.OK),
    /** B. Scanned before: do not let it in twice. */
    ALREADY_USED(HttpStatus.CONFLICT),
    /** C. The QR code is not a ticket code, or no ticket has this code. */
    INVALID(HttpStatus.NOT_FOUND),
    /** D. The booking or the event was cancelled. */
    CANCELLED(HttpStatus.GONE),
    /** E. The ticket is for an event this usher is not scanning. */
    WRONG_EVENT(HttpStatus.CONFLICT),
    /** The booking is still waiting for the organizer, or was rejected (not confirmed/paid). */
    NOT_CONFIRMED(HttpStatus.CONFLICT);

    private final HttpStatus httpStatus;

    ScanOutcome(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() { return httpStatus; }
}
