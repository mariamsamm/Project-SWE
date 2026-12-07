package com.eventsapp.organizer.dto;

import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.Venue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Converts a database Event into the JSON response. */
public final class EventMapper {

    private EventMapper() {
    }

    /** @param reservedByTicketCategory ticket category id -> tickets reserved by pending + confirmed registrations */
    public static EventResponse toResponse(Event event, Map<Long, Integer> reservedByTicketCategory,
                                           String organizerName, String organizationName) {
        List<TicketResponse> tickets = event.getTickets().stream()
                .map(t -> new TicketResponse(t.getId(), t.getName(), t.getPrice(), t.getCapacity(),
                        Math.max(0, t.getCapacity() - reservedByTicketCategory.getOrDefault(t.getId(), 0)),
                        t.getDescription(), t.getSaleStart(), t.getSaleEnd(), t.getMaxPerOrder(), t.isPaused()))
                .toList();

        Venue venue = event.getVenue();
        VenueResponse venueResponse = new VenueResponse(venue.getName(), venue.getLocation(), venue.getImagePath());

        int reservedTotal = reservedByTicketCategory.values().stream().mapToInt(Integer::intValue).sum();
        int seatsLeft = Math.max(0, event.getCapacity() - reservedTotal);

        boolean open = event.getStatus() == EventStatus.PUBLISHED
                && !LocalDateTime.now().isAfter(event.getRegistrationDeadline());

        Integer categoryId = event.getCategory() == null ? null : event.getCategory().getId();
        String categoryName = event.getCategory() == null ? null : event.getCategory().getName();

        return new EventResponse(
                event.getId(),
                event.getOrganizerId(),
                organizerName,
                organizationName,
                event.getName(),
                categoryId,
                categoryName,
                event.getImagePath(),
                event.getStartDateTime(),
                event.getEndDateTime(),
                event.getRegistrationDeadline(),
                event.getAbout(),
                tickets,
                venueResponse,
                new ArrayList<>(event.getFacilities()),
                event.getCapacity(),
                seatsLeft,
                event.getApprovalMode(),
                event.getStatus(),
                event.getAdminFeedback() == null ? "" : event.getAdminFeedback(),
                event.getSubmittedAt(),
                event.getPublishedAt(),
                open);
    }
}