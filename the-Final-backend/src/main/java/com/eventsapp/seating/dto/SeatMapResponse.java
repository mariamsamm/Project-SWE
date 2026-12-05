package com.eventsapp.seating.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the event page needs to draw the seat map.
 * seats are short arrays to keep the answer small for big venues:
 *   [seatId, ticketCategoryId, rowIndex, seatNumber, status, columnIndex]
 * status: "A" available, "H" held by someone else, "B" booked,
 *         "M" held by me (part of my 10-minute hold), "Y" booked by me.
 */
public record SeatMapResponse(
        Long eventId,
        boolean enabled,
        String layout,
        int seatsPerRow,
        int cols,
        int holdSeconds,
        Integer mySecondsLeft,
        List<Zone> zones,
        List<String> rows, // row labels from the stage back; "" = walkway row
        List<Object[]> seats) {

    /** One price area of the venue = one ticket type. */
    public record Zone(Long ticketCategoryId, String name, BigDecimal price) {
    }

    public static SeatMapResponse disabled(Long eventId) {
        return new SeatMapResponse(eventId, false, null, 0, 0, 0, null, List.of(), List.of(), List.of());
    }
}
