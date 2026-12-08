package com.eventsapp.registration.dto;

import com.eventsapp.registration.model.RegistrationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * What anyone sees after scanning a ticket's QR code (GET /api/public/tickets/{code}).
 * No email or ids of the holder, only the name shortened to "Mariam S.".
 *   valid            the ticket is CONFIRMED (paid or free), so it gets you in
 *   paid             money was paid for it (false for free tickets)
 *   canGiveFeedback  the ticket was checked in at the event, so the holder can rate it
 */
public record TicketCheckResponse(
        String ticketCode,
        RegistrationStatus status,
        boolean valid,
        boolean paid,
        BigDecimal totalAmount,
        String holderName,
        Long eventId,
        String eventName,
        LocalDateTime eventStart,
        LocalDateTime eventEnd,
        String venueName,
        List<RegistrationItemResponse> items,
        LocalDateTime checkedInAt,
        boolean canGiveFeedback) {
}
