package com.eventsapp.ticket.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Everything printed on the e-ticket and put in the calendar event, read once from the database. */
public record TicketInfo(
        Long ticketId,
        String ticketCode,
        Long eventId,
        String eventName,
        String eventAbout,
        LocalDateTime start,
        LocalDateTime end,
        String venueName,
        String venueLocation,
        Long attendeeId,
        String attendeeName,
        String attendeeEmail,
        List<Line> lines,
        BigDecimal total) {

    /** One ticket type of the booking, e.g. 2 x VIP at 300.00. */
    public record Line(String ticketType, int quantity, BigDecimal unitPrice) {
    }

    /** How many people this ticket lets in. */
    public int attendees() {
        int sum = 0;
        for (Line line : lines) {
            sum += line.quantity();
        }
        return sum;
    }

    /** "Main campus courtyard, University Campus" (or just one of them). */
    public String place() {
        if (venueName == null || venueName.isBlank()) return venueLocation == null ? "" : venueLocation;
        if (venueLocation == null || venueLocation.isBlank()) return venueName;
        return venueName + ", " + venueLocation;
    }
}
