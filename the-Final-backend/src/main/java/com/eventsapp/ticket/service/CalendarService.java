package com.eventsapp.ticket.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * "Add to calendar".
 * Google Calendar: a link that opens Google Calendar with the event already filled in.
 * Apple Calendar (and Outlook): an .ics file; opening it adds the event.
 * Event times are saved in the database as local time (app.timezone, Cairo by default) and sent as UTC.
 */
@Service
public class CalendarService {

    private static final DateTimeFormatter UTC_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final ZoneId zone;

    public CalendarService(@Value("${app.timezone:Africa/Cairo}") String timezone) {
        this.zone = ZoneId.of(timezone);
    }

    /** https://calendar.google.com/calendar/render?action=TEMPLATE&text=...&dates=START/END&details=...&location=... */
    public String googleCalendarUrl(TicketInfo t) {
        return "https://calendar.google.com/calendar/render?action=TEMPLATE"
                + "&text=" + encode(t.eventName())
                + "&dates=" + utc(t.start()) + "/" + utc(t.end())
                + "&details=" + encode(details(t))
                + "&location=" + encode(t.place());
    }

    /** The .ics file (iCalendar, RFC 5545) with a reminder 1 hour before. */
    public String ics(TicketInfo t) {
        StringBuilder ics = new StringBuilder();
        line(ics, "BEGIN:VCALENDAR");
        line(ics, "VERSION:2.0");
        line(ics, "PRODID:-//EventHub//E-Ticket//EN");
        line(ics, "CALSCALE:GREGORIAN");
        line(ics, "METHOD:PUBLISH");
        line(ics, "BEGIN:VEVENT");
        line(ics, "UID:ticket-" + t.ticketId() + "@eventhub");
        line(ics, "DTSTAMP:" + UTC_STAMP.format(LocalDateTime.now(ZoneOffset.UTC)));
        line(ics, "DTSTART:" + utc(t.start()));
        line(ics, "DTEND:" + utc(t.end()));
        line(ics, "SUMMARY:" + escape(t.eventName()));
        line(ics, "LOCATION:" + escape(t.place()));
        line(ics, "DESCRIPTION:" + escape(details(t)));
        line(ics, "STATUS:CONFIRMED");
        line(ics, "BEGIN:VALARM");
        line(ics, "ACTION:DISPLAY");
        line(ics, "TRIGGER:-PT1H");
        line(ics, "DESCRIPTION:" + escape(t.eventName() + " starts in 1 hour"));
        line(ics, "END:VALARM");
        line(ics, "END:VEVENT");
        line(ics, "END:VCALENDAR");
        return ics.toString();
    }

    /** File name for downloads, e.g. "christmas-celebration.ics". */
    public String fileName(TicketInfo t) {
        String slug = t.eventName().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return (slug.isEmpty() ? "event" : slug) + ".ics";
    }

    // ---------- helpers ----------

    private String details(TicketInfo t) {
        return "Your EventHub ticket\n"
                + "Ticket code: " + t.ticketCode() + "\n"
                + "Attendee: " + t.attendeeName() + " (" + t.attendees() + (t.attendees() == 1 ? " person" : " people") + ")\n"
                + "Show the QR code of your e-ticket at the entrance.";
    }

    private String utc(LocalDateTime local) {
        return UTC_STAMP.format(local.atZone(zone).withZoneSameInstant(ZoneOffset.UTC));
    }

    private static String encode(String text) {
        return URLEncoder.encode(text == null ? "" : text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Text values must escape \ ; , and new lines. */
    private static String escape(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
                .replace("\r\n", "\\n").replace("\n", "\\n");
    }

    /** Every line ends with CRLF and long lines are folded at 75 bytes (a new line that starts with a space). */
    private static void line(StringBuilder out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= 75) {
            out.append(text).append("\r\n");
            return;
        }
        int used = 0;
        int limit = 75;
        StringBuilder part = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            int size = ch.getBytes(StandardCharsets.UTF_8).length;
            if (used + size > limit) {
                out.append(part).append("\r\n ");
                part.setLength(0);
                used = 0;
                limit = 74; // the space at the start of the folded line counts
            }
            part.append(ch);
            used += size;
            i += Character.charCount(cp);
        }
        out.append(part).append("\r\n");
    }
}
