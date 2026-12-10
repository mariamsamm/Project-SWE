package com.eventsapp.ticket.dto;

/** The result of sending the e-ticket by email. method = BREVO, SMTP or NONE (email not set up). */
public record EmailTicketResponse(boolean sent, String method, String to, String message) {
}
