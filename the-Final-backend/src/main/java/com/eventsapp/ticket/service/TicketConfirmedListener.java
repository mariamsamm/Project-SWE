package com.eventsapp.ticket.service;

import com.eventsapp.ticket.dto.EmailTicketResponse;
import com.eventsapp.ticket.event.TicketConfirmedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * When a booking is confirmed, email the PDF e-ticket and the calendar file to the attendee.
 * Runs only after the booking is really saved (AFTER_COMMIT) and in the background (@Async),
 * so a slow or broken mail server never stops a booking.
 */
@Component
public class TicketConfirmedListener {

    private static final Logger log = LoggerFactory.getLogger(TicketConfirmedListener.class);

    private final TicketInfoService info;
    private final TicketEmailService email;

    public TicketConfirmedListener(TicketInfoService info, TicketEmailService email) {
        this.info = info;
        this.email = email;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onConfirmed(TicketConfirmedEvent event) {
        try {
            EmailTicketResponse result = email.send(info.forRegistration(event.registrationId()));
            log.info("E-ticket of booking {}: {}", event.registrationId(), result.message());
        } catch (RuntimeException e) {
            log.warn("E-ticket of booking {} was not emailed: {}", event.registrationId(), e.getMessage());
        }
    }
}
