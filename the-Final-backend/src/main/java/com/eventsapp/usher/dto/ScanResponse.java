package com.eventsapp.usher.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The result of one scan. "outcome" says what happened, "message" is a sentence for the screen.
 * The ticket details are only filled when the ticket belongs to the usher's event
 * (never for INVALID or WRONG_EVENT, so nothing leaks about other events).
 */
public record ScanResponse(
        ScanOutcome outcome,
        boolean valid,
        String message,
        Long ticketId,
        String ticketCode,
        String attendeeName,
        Long eventId,
        String eventName,
        LocalDateTime eventStart,
        LocalDateTime eventEnd,
        List<TicketLine> ticketTypes,
        int attendees,
        LocalDateTime checkedInAt,
        Long checkedInBy,
        String checkedInByName) {

    /** For INVALID and WRONG_EVENT: just the outcome and the message. */
    public static ScanResponse error(ScanOutcome outcome, String message) {
        return new ScanResponse(outcome, false, message, null, null, null, null, null, null, null,
                List.of(), 0, null, null, null);
    }
}
