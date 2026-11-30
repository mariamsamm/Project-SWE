package com.eventsapp.organizer.dto;

import java.math.BigDecimal;

/** seatsLeft = capacity minus the tickets already reserved (pending + confirmed registrations). */
public record TicketResponse(Long id, String name, BigDecimal price, int capacity, int seatsLeft) {
}
