package com.eventsapp.registration.controller;

import com.eventsapp.registration.dto.TicketCheckResponse;
import com.eventsapp.registration.service.RegistrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The ticket QR code is a link to the website's ticket check page, which calls this.
 * No login needed: the code itself is the key, like a printed ticket.
 * (Letting someone in is still done by the organizer's check-in scanner, not here.)
 */
@RestController
@RequestMapping("/api/public/tickets")
public class PublicTicketController {

    private final RegistrationService service;

    public PublicTicketController(RegistrationService service) {
        this.service = service;
    }

    /** GET /api/public/tickets/EH-ABCD-1234 */
    @GetMapping("/{ticketCode}")
    public TicketCheckResponse check(@PathVariable String ticketCode) {
        return service.checkTicket(ticketCode);
    }
}
