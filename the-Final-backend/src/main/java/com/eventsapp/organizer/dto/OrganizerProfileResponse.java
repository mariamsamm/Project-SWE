package com.eventsapp.organizer.dto;

public record OrganizerProfileResponse(
        Long organizerId,
        String fullName,
        String organizationName,
        String department,
        String bio,
        int finishedEventsCount,
        Double averageOrganizerRating,
        long organizerRatingCount) {
}