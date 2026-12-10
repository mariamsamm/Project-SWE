package com.eventsapp.ticket.controller;

import com.eventsapp.ticket.dto.CalendarLinksResponse;
import com.eventsapp.ticket.dto.EmailTicketResponse;
import com.eventsapp.ticket.service.CalendarService;
import com.eventsapp.ticket.service.TicketDocuments;
import com.eventsapp.ticket.service.TicketEmailService;
import com.eventsapp.ticket.service.TicketInfo;
import com.eventsapp.ticket.service.TicketInfoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * The e-ticket of a CONFIRMED booking: PDF, "Add to calendar" and "Email me my ticket".
 * participantId is the id of the logged-in PARTICIPANT; the booking must be his.
 */
@RestController
@RequestMapping("/api/participants/{participantId}/registrations/{registrationId}")
public class TicketController {

    private final TicketInfoService info;
    private final TicketDocuments documents;
    private final CalendarService calendar;
    private final TicketEmailService email;

    public TicketController(TicketInfoService info, TicketDocuments documents, CalendarService calendar,
                            TicketEmailService email) {
        this.info = info;
        this.documents = documents;
        this.calendar = calendar;
        this.email = email;
    }

    /** The PDF e-ticket. Opens in the browser; add ?download=true to save it as a file. */
    @GetMapping("/ticket.pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long participantId, @PathVariable Long registrationId,
                                      @RequestParam(defaultValue = "false") boolean download) {
        TicketInfo t = info.forParticipant(participantId, registrationId);
        String name = "eventhub-ticket-" + t.ticketCode() + ".pdf";
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(name).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(documents.pdf(t));
    }

    /** The .ics file: Apple Calendar, Outlook and Google Calendar (import) add the event when it is opened. */
    @GetMapping("/calendar.ics")
    public ResponseEntity<byte[]> ics(@PathVariable Long participantId, @PathVariable Long registrationId) {
        TicketInfo t = info.forParticipant(participantId, registrationId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(calendar.fileName(t)).build().toString())
                .body(documents.ics(t).getBytes(StandardCharsets.UTF_8));
    }

    /** The two "Add to calendar" buttons: a Google Calendar link and the .ics address (for Apple Calendar). */
    @GetMapping("/calendar")
    public CalendarLinksResponse calendarLinks(@PathVariable Long participantId, @PathVariable Long registrationId) {
        TicketInfo t = info.forParticipant(participantId, registrationId);
        String icsUrl = "/api/participants/" + participantId + "/registrations/" + registrationId + "/calendar.ics";
        return new CalendarLinksResponse(t.ticketId(), t.eventName(), t.start(), t.end(), t.place(),
                calendar.googleCalendarUrl(t), icsUrl);
    }

    /** "Email me my ticket": sends the PDF and the .ics file to the participant's email again. */
    @PostMapping("/email-ticket")
    public EmailTicketResponse emailTicket(@PathVariable Long participantId, @PathVariable Long registrationId) {
        return email.send(info.forParticipant(participantId, registrationId));
    }
}
