package com.eventsapp.feedback.dto;

import java.time.LocalDateTime;

/**
 * One event the user went to (confirmed ticket and the event date has passed),
 * with the user's rating if they already rated it. feedbackId is null when not rated yet.
 */
public record AttendedEventResponse(
        Long eventId,
        String eventName,
        String imagePath,
        String venueName,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        String ticketCode,
        Long feedbackId,
        Integer rating,
        String comment) {
}
