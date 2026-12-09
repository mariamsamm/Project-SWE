package com.eventsapp.usher.dto;

/**
 * Check-in numbers of one event.
 * "Tickets" count QR codes (one confirmed booking = one QR code), "attendees" count people
 * (a booking with 2 tickets lets 2 people in). Only CONFIRMED bookings are valid tickets.
 */
public record CheckInStatsResponse(
        Long eventId,
        String eventName,
        int totalValidTickets,
        int checkedInTickets,
        int remainingTickets,
        int totalAttendees,
        int checkedInAttendees,
        int remainingAttendees,
        int ushersOnEvent,
        int scannedByMe) {
}
