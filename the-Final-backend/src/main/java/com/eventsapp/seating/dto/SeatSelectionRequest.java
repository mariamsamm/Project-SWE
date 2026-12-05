package com.eventsapp.seating.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Seats a participant wants to hold or release on one event. */
public record SeatSelectionRequest(
        @NotNull(message = "eventId is required") Long eventId,
        @Size(max = 10, message = "you can choose up to 10 seats") List<Long> seatIds) {
}
