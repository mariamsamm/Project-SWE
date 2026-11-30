package com.eventsapp.organizer.dto;

import com.eventsapp.organizer.model.ApprovalMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The JSON the organizer page sends to create or update an event.
 * There is no capacity: the event capacity is the sum of the ticket capacities.
 * categoryId comes from GET /api/categories (optional). approvalMode is MANUAL or AUTOMATIC (default AUTOMATIC).
 */
public record EventRequest(
        @NotBlank(message = "event name is required")
        @Size(max = 150, message = "event name is too long (max 150 characters)") String name,
        Integer categoryId,
        @Size(max = 255, message = "image path is too long (max 255 characters)") String imagePath,
        @NotNull(message = "start date and time is required") LocalDateTime startDateTime,
        @NotNull(message = "end date and time is required") LocalDateTime endDateTime,
        @NotNull(message = "registration deadline is required") LocalDateTime registrationDeadline,
        @NotBlank(message = "about is required")
        @Size(max = 4000, message = "about is too long (max 4000 characters)") String about,
        @NotEmpty(message = "at least one ticket category is required") List<@Valid TicketRequest> tickets,
        @NotNull(message = "venue is required") @Valid VenueRequest venue,
        List<String> facilities,
        ApprovalMode approvalMode) {
}
