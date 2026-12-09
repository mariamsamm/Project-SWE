package com.eventsapp.usher.service;

import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import com.eventsapp.usher.dto.ScanOutcome;
import com.eventsapp.usher.dto.ScanResponse;
import com.eventsapp.usher.dto.TicketLine;
import com.eventsapp.usher.repository.EventUsherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scanning a ticket QR code at the door.
 * Checks, in this order: the usher works at the event -> the code is a real ticket -> the ticket is for this
 * event -> the booking/event is not cancelled -> the booking is confirmed (this project has no payment table,
 * CONFIRMED is the "booked and paid" state) -> the ticket was not used before. Then it is checked in.
 */
@Service
public class TicketScanService {

    /** The ticket code inside the QR code, e.g. EH-3F2A-91C0 (see TicketCodeGenerator). */
    private static final Pattern TICKET_CODE = Pattern.compile("EH-[0-9A-F]{4}-[0-9A-F]{4}");

    private final UserService userService;
    private final UserRepository users;
    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final EventUsherRepository assignments;

    public TicketScanService(UserService userService, UserRepository users, EventRepository events,
                             RegistrationRepository registrations, EventUsherRepository assignments) {
        this.userService = userService;
        this.users = users;
        this.events = events;
        this.registrations = registrations;
        this.assignments = assignments;
    }

    @Transactional
    public ScanResponse scan(Long usherId, Long eventId, String qrData) {
        Event event = assignedEvent(usherId, eventId);

        // C. invalid: not a ticket code, or no ticket with this code
        Optional<String> code = ticketCodeIn(qrData);
        if (code.isEmpty()) {
            return ScanResponse.error(ScanOutcome.INVALID, "Invalid QR code: this is not an EventHub ticket.");
        }
        Optional<Registration> found = registrations.findByTicketCode(code.get());
        if (found.isEmpty()) {
            return ScanResponse.error(ScanOutcome.INVALID, "Invalid ticket: no ticket has the code " + code.get() + ".");
        }
        Registration ticket = found.get();

        // E. wrong event (no details of the other event are sent back)
        if (!ticket.getEventId().equals(eventId)) {
            return ScanResponse.error(ScanOutcome.WRONG_EVENT,
                    "Wrong event: this ticket is not for \"" + event.getName() + "\".");
        }
        return verifyAndCheckIn(ticket, event, usherId, true);
    }

    /** firstTry = false after another usher checked the same ticket in a moment before. */
    private ScanResponse verifyAndCheckIn(Registration ticket, Event event, Long usherId, boolean firstTry) {
        // D. cancelled booking or cancelled event
        if (ticket.getStatus() == RegistrationStatus.CANCELLED) {
            return result(ScanOutcome.CANCELLED, "This ticket was cancelled. Do not let it in.", ticket, event);
        }
        if (event.getStatus() == EventStatus.CANCELLED) {
            return result(ScanOutcome.CANCELLED, "This event was cancelled.", ticket, event);
        }
        // the booking must be confirmed (= booked and paid)
        if (ticket.getStatus() == RegistrationStatus.REJECTED) {
            return result(ScanOutcome.NOT_CONFIRMED, "This booking was rejected by the organizer.", ticket, event);
        }
        if (ticket.getStatus() != RegistrationStatus.CONFIRMED) {
            return result(ScanOutcome.NOT_CONFIRMED,
                    "This booking is not confirmed yet (" + ticket.getStatus() + ").", ticket, event);
        }
        // B. already used
        if (ticket.getCheckedInAt() != null) {
            return result(ScanOutcome.ALREADY_USED,
                    "Already scanned at " + ticket.getCheckedInAt() + ". Do not let it in twice.", ticket, event);
        }

        // A. valid: one UPDATE ... WHERE checked_in_at IS NULL, so two ushers can never both succeed
        LocalDateTime now = LocalDateTime.now();
        int changed = registrations.markCheckedIn(ticket.getId(), usherId, now, RegistrationStatus.CONFIRMED);
        // the update cleared the persistence context, so read the ticket and the event again
        // (a locking read, so we see what the other usher saved and not an old snapshot)
        Registration fresh = registrations.lockById(ticket.getId()).orElseThrow();
        Event freshEvent = events.findById(event.getId()).orElseThrow();
        if (changed == 0) {
            if (!firstTry) {
                throw new IllegalStateException("Check-in of ticket " + ticket.getId() + " failed twice.");
            }
            // somebody changed the ticket between our read and our update: decide again with the new data
            return verifyAndCheckIn(fresh, freshEvent, usherId, false);
        }
        return result(ScanOutcome.VALID, "Valid ticket. Welcome, " + attendeeName(fresh) + "!", fresh, freshEvent);
    }

    // ---------- helpers ----------

    /** The user must be an active usher who works at this event. */
    Event assignedEvent(Long usherId, Long eventId) {
        userService.requireRole(usherId, Role.USHER);
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        if (!assignments.existsByEventIdAndUsherId(eventId, usherId)) {
            throw new ForbiddenException("You are not assigned to the event \"" + event.getName() + "\".");
        }
        return event;
    }

    /** Finds the ticket code in what the camera read (works for "EH-3F2A-91C0" and "eh-3f2a-91c0 "). */
    private static Optional<String> ticketCodeIn(String qrData) {
        if (qrData == null) return Optional.empty();
        Matcher m = TICKET_CODE.matcher(qrData.trim().toUpperCase());
        return m.find() ? Optional.of(m.group()) : Optional.empty();
    }

    private ScanResponse result(ScanOutcome outcome, String message, Registration ticket, Event event) {
        String scannedByName = ticket.getCheckedInBy() == null ? null
                : users.findById(ticket.getCheckedInBy()).map(User::getFullName).orElse(null);
        return new ScanResponse(outcome, outcome == ScanOutcome.VALID, message,
                ticket.getId(), ticket.getTicketCode(), attendeeName(ticket),
                event.getId(), event.getName(), event.getStartDateTime(), event.getEndDateTime(),
                ticketLines(ticket, event), attendees(ticket),
                ticket.getCheckedInAt(), ticket.getCheckedInBy(), scannedByName);
    }

    private String attendeeName(Registration ticket) {
        return users.findById(ticket.getUserId()).map(User::getFullName).orElse("(deleted user)");
    }

    static List<TicketLine> ticketLines(Registration ticket, Event event) {
        Map<Long, String> names = new HashMap<>();
        for (TicketCategory t : event.getTickets()) {
            names.put(t.getId(), t.getName());
        }
        List<TicketLine> lines = new ArrayList<>();
        for (RegistrationItem item : ticket.getItems()) {
            lines.add(new TicketLine(names.getOrDefault(item.getTicketCategoryId(), "(removed ticket type)"),
                    item.getQuantity()));
        }
        return lines;
    }

    /** How many people this QR code lets in (the sum of the quantities). */
    static int attendees(Registration ticket) {
        int total = 0;
        for (RegistrationItem item : ticket.getItems()) {
            total += item.getQuantity();
        }
        return total;
    }
}
