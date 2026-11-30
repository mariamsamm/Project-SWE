package com.eventsapp.registration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** "I want quantity tickets of this ticket category." (1 to 10 per ticket type, like the database rule.) */
public record TicketSelection(
        @NotNull(message = "ticketCategoryId is required") Long ticketCategoryId,
        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 10, message = "quantity cannot be more than 10") Integer quantity) {
}
