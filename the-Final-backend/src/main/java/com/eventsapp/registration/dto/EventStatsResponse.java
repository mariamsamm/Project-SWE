package com.eventsapp.registration.dto;

import com.eventsapp.organizer.model.EventStatus;

/** The same numbers as the event_stats view of the database: one row per event of the organizer. */
public record EventStatsResponse(
        Long eventId,
        String name,
        EventStatus status,
        int capacity,
        int confirmedTickets,
        int pendingRegistrations,
        int checkedIn) {
}
