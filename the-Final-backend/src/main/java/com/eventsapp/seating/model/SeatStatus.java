package com.eventsapp.seating.model;

/**
 * AVAILABLE --hold--> HELD (10 minutes, one person) --book--> BOOKED
 * A hold that runs out, or a booking that is cancelled / rejected, makes the seat AVAILABLE again.
 */
public enum SeatStatus {
    AVAILABLE,
    HELD,
    BOOKED
}
