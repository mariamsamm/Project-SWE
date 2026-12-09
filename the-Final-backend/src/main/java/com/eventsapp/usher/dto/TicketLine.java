package com.eventsapp.usher.dto;

/** One ticket type of a booking, e.g. "VIP" x 1. */
public record TicketLine(String ticketType, int quantity) {
}
