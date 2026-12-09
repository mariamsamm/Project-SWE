package com.eventsapp.usher.dto;

import java.time.LocalDateTime;
import java.util.List;

/** One ticket that was scanned at the door, and which usher scanned it. */
public record CheckInRecord(
        Long ticketId,
        String ticketCode,
        String attendeeName,
        List<TicketLine> ticketTypes,
        int attendees,
        LocalDateTime checkedInAt,
        Long checkedInBy,
        String checkedInByName) {
}
