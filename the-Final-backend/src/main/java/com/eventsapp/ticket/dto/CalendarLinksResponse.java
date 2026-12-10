package com.eventsapp.ticket.dto;

import java.time.LocalDateTime;

/**
 * The "Add to calendar" buttons.
 * googleCalendarUrl: open it in a new tab (Google Calendar).
 * icsUrl: download it (Apple Calendar, Outlook and others open .ics files).
 */
public record CalendarLinksResponse(
        Long ticketId,
        String eventName,
        LocalDateTime start,
        LocalDateTime end,
        String location,
        String googleCalendarUrl,
        String icsUrl) {
}
