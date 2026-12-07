package com.eventsapp.organizer.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * seatsLeft = capacity minus the tickets already reserved (pending + confirmed registrations).
 * description, saleStart, saleEnd and maxPerOrder are null when the organizer didn't set them.
 */
public record TicketResponse(Long id, String name, BigDecimal price, int capacity, int seatsLeft,
                             String description, LocalDateTime saleStart, LocalDateTime saleEnd,
                             Integer maxPerOrder, boolean paused) {
}
