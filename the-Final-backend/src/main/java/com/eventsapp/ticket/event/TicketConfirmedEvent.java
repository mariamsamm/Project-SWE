package com.eventsapp.ticket.event;

/** Sent by RegistrationService when a booking becomes CONFIRMED (at once, or when the organizer approves it). */
public record TicketConfirmedEvent(Long registrationId) {
}
