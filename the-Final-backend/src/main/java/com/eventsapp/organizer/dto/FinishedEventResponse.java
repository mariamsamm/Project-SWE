package com.eventsapp.organizer.dto;

/** A finished concert with the average ratings people gave it (null = nobody rated yet). */
public record FinishedEventResponse(
        EventResponse event,
        Double averageEventRating,
        Double averageOrganizerRating,
        long feedbackCount) {
}