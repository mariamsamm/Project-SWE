package com.eventsapp.registration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RegisterForEventRequest(
        @NotNull(message = "eventId is required") Long eventId,
        @NotEmpty(message = "choose at least one ticket") List<@Valid TicketSelection> items) {
}
