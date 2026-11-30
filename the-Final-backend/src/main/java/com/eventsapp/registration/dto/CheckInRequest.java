package com.eventsapp.registration.dto;

import jakarta.validation.constraints.NotBlank;

/** The ticket code read from the QR code, e.g. EH-3F2A-91C0. */
public record CheckInRequest(@NotBlank(message = "ticketCode is required") String ticketCode) {
}
