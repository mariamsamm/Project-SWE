package com.eventsapp.organizer.dto;

import com.eventsapp.organizer.model.ApprovalMode;
import com.eventsapp.organizer.model.EventStatus;

import java.time.LocalDateTime;
import java.util.List;

/** registrationOpen = published, deadline not passed. seatsLeft = capacity minus reserved tickets. */
public record EventResponse(
        Long id,
        Long organizerId,
        String organizerName,
        String organizationName,
        String name,
        Integer categoryId,
        String categoryName,
        String imagePath,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        LocalDateTime registrationDeadline,
        String about,
        List<TicketResponse> tickets,
        VenueResponse venue,
        List<String> facilities,
        int capacity,
        int seatsLeft,
        ApprovalMode approvalMode,
        EventStatus status,
        String adminFeedback,
        LocalDateTime submittedAt,
        LocalDateTime publishedAt,
        boolean registrationOpen) {
}