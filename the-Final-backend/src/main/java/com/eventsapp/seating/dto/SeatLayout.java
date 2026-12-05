package com.eventsapp.seating.dto;

import java.util.List;

/**
 * The hall the organizer drew (Create event page → Tickets → Theatre seat map).
 *
 *   rows x cols      grid size, walkways included (up to 40 x 50)
 *   aisleCols        walkway columns (0-based), aisleRows walkway rows (0-based)
 *   sections         ticket type names; a digit in grid = position in this list
 *   grid             one text per row, one character per place: a digit = a seat of that section, "." = no seat
 *
 * Example: sections ["Front Stalls", "Balcony"], grid ["000.000", "111.111"].
 * seatsPerRow is only read from older pages that sent { enabled, seatsPerRow }.
 */
public record SeatLayout(
        boolean enabled,
        Integer rows,
        Integer cols,
        Integer seatsPerRow,
        List<Integer> aisleCols,
        List<Integer> aisleRows,
        List<String> sections,
        List<String> grid) {

    public static SeatLayout off() {
        return new SeatLayout(false, null, null, null, List.of(), List.of(), List.of(), List.of());
    }
}
