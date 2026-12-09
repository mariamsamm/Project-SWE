package com.eventsapp.usher.dto;

import com.eventsapp.organizer.model.EventStatus;

import java.time.LocalDateTime;

/** One event on the usher's dashboard. */
public record AssignedEventResponse(Long eventId, String name, EventStatus status, LocalDateTime startDateTime,
                                    LocalDateTime endDateTime, String venueName, String venueLocation,
                                    LocalDateTime assignedAt) {
}
