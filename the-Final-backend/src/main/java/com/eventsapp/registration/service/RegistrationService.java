package com.eventsapp.registration.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.model.ApprovalMode;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.dto.EventStatsResponse;
import com.eventsapp.registration.dto.RegistrationItemResponse;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.TicketCheckResponse;
import com.eventsapp.registration.dto.TicketSelection;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.ticket.event.TicketConfirmedEvent;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The registration system.
 * participant picks tickets -> booking with a ticket code is saved
 * (CONFIRMED at once on AUTOMATIC events, PENDING on MANUAL events) ->
 * organizer confirms or rejects pending bookings -> organizer scans the ticket code at the door (check-in).
 */
@Service
public class RegistrationService {

    private static final Set<RegistrationStatus> ACTIVE =
            Set.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED);

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final UserService userService;
    private final NotificationService notifications;
    private final SeatService seats;
    private final TicketCodeGenerator codes;
    private final ApplicationEventPublisher publisher;

    public RegistrationService(EventRepository events, RegistrationRepository registrations,
                               UserService userService, NotificationService notifications,
                               SeatService seats, TicketCodeGenerator codes, ApplicationEventPublisher publisher) {
        this.events = events;
        this.registrations = registrations;
        this.userService = userService;
        this.notifications = notifications;
        this.seats = seats;
        this.codes = codes;
        this.publisher = publisher;
    }

    // ---------- participant ----------

    @Transactional
    public RegistrationResponse register(Long userId, Long eventId, List<TicketSelection> selections) {
        User participant = userService.requireRole(userId, Role.PARTICIPANT);
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ConflictException("This event is not open for registration.");
        }
        if (LocalDateTime.now().isAfter(event.getRegistrationDeadline())) {
            throw new ConflictException("Registration for this event is closed.");
        }
        if (selections == null || selections.isEmpty()) {
            throw new BadRequestException("Choose at least one ticket.");
        }
        if (registrations.findFirstByUserIdAndEventIdAndStatusIn(userId, eventId, ACTIVE).isPresent()) {
            throw new ConflictException("You already have a registration for this event.");
        }

        Map<Long, TicketCategory> ticketsById = new HashMap<>();
        for (TicketCategory t : event.getTickets()) {
            ticketsById.put(t.getId(), t);
        }
        Map<Long, Integer> reserved = seats.reservedByCategory(eventId);

        Registration reg = new Registration(eventId, userId);
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> seen = new HashSet<>();
        for (TicketSelection selection : selections) {
            if (!seen.add(selection.ticketCategoryId())) {
                throw new BadRequestException("The same ticket type was chosen more than once. Use one quantity per type.");
            }
            TicketCategory ticket = ticketsById.get(selection.ticketCategoryId());
            if (ticket == null) {
                throw new BadRequestException("Ticket type " + selection.ticketCategoryId()
                        + " does not belong to this event.");
            }
            // optional ticket settings chosen by the organizer
            if (ticket.isPaused()) {
                throw new ConflictException("\"" + ticket.getName() + "\" tickets are not on sale right now.");
            }
            LocalDateTime now = LocalDateTime.now();
            if (ticket.getSaleStart() != null && now.isBefore(ticket.getSaleStart())) {
                throw new ConflictException("\"" + ticket.getName() + "\" tickets are not on sale yet.");
            }
            if (ticket.getSaleEnd() != null && !now.isBefore(ticket.getSaleEnd())) {
                throw new ConflictException("Sales of \"" + ticket.getName() + "\" tickets have ended.");
            }
            if (ticket.getMaxPerOrder() != null && selection.quantity() > ticket.getMaxPerOrder()) {
                throw new BadRequestException("You can buy up to " + ticket.getMaxPerOrder()
                        + " \"" + ticket.getName() + "\" tickets per booking.");
            }

            int left = ticket.getCapacity() - reserved.getOrDefault(ticket.getId(), 0);
            if (selection.quantity() > left) {
                throw new ConflictException("Not enough \"" + ticket.getName() + "\" tickets left (" + Math.max(0, left) + " left).");
            }
            reg.addItem(new RegistrationItem(ticket.getId(), selection.quantity(), ticket.getPrice()));
            total = total.add(ticket.getPrice().multiply(BigDecimal.valueOf(selection.quantity())));
        }
        reg.setTotalAmount(total);
        reg.setTicketCode(codes.next());

        boolean automatic = event.getApprovalMode() == ApprovalMode.AUTOMATIC;
        if (automatic) {
            reg.confirm(null);
        }
        reg = registrations.save(reg);

        if (automatic) {
            notifications.send(event.getOrganizerId(), "New registration #" + reg.getId() + " from "
                    + participant.getFullName() + " for \"" + event.getName() + "\" (confirmed automatically).");
            notifications.send(userId, "Your registration for \"" + event.getName()
                    + "\" is confirmed. Your ticket code: " + reg.getTicketCode());
            // emails the PDF e-ticket and the calendar file once the booking is saved
            publisher.publishEvent(new TicketConfirmedEvent(reg.getId()));
        } else {
            notifications.send(event.getOrganizerId(), "New registration #" + reg.getId() + " from "
                    + participant.getFullName() + " for \"" + event.getName() + "\" is waiting for your approval.");
            notifications.send(userId, "Your registration for \"" + event.getName()
                    + "\" was received and is waiting for the organizer's approval.");
        }
        return toResponse(reg);
    }

    /** "My tickets". */
    @Transactional(readOnly = true)
    public List<RegistrationResponse> myRegistrations(Long userId) {
        userService.requireRole(userId, Role.PARTICIPANT);
        return registrations.findByUserIdOrderByIdDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RegistrationResponse cancel(Long userId, Long registrationId) {
        User participant = userService.requireRole(userId, Role.PARTICIPANT);
        Registration reg = registrations.findById(registrationId)
                .filter(r -> r.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Registration " + registrationId + " was not found."));
        Event event = events.findById(reg.getEventId()).orElse(null);
        if (event != null && event.getStartDateTime().isBefore(LocalDateTime.now())) {
            throw new ConflictException("The event already started, so the registration cannot be cancelled.");
        }
        reg.cancel();
        registrations.save(reg);
        if (event != null) {
            notifications.send(event.getOrganizerId(), participant.getFullName() + " cancelled registration #"
                    + reg.getId() + " for \"" + event.getName() + "\".");
        }
        return toResponse(reg);
    }

    // ---------- organizer ----------

    /** The participants of one event ("Manage event"). */
    @Transactional(readOnly = true)
    public List<RegistrationResponse> registrationsForEvent(Long organizerId, Long eventId) {
        ownedEvent(organizerId, eventId);
        return registrations.findByEventIdOrderByIdAsc(eventId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RegistrationResponse approve(Long organizerId, Long registrationId) {
        Registration reg = ownedRegistration(organizerId, registrationId);
        Event event = events.findById(reg.getEventId()).orElseThrow();
        reg.confirm(organizerId);
        registrations.save(reg);
        notifications.send(reg.getUserId(), "Your registration for \"" + event.getName()
                + "\" was confirmed. Your ticket code: " + reg.getTicketCode());
        // emails the PDF e-ticket and the calendar file once the approval is saved
        publisher.publishEvent(new TicketConfirmedEvent(reg.getId()));
        return toResponse(reg);
    }

    /** The reason is optional and only sent in the notification. */
    @Transactional
    public RegistrationResponse reject(Long organizerId, Long registrationId, String reason) {
        Registration reg = ownedRegistration(organizerId, registrationId);
        Event event = events.findById(reg.getEventId()).orElseThrow();
        reg.reject(organizerId);
        registrations.save(reg);
        String note = (reason == null || reason.isBlank()) ? "" : " Reason: " + reason.trim();
        notifications.send(reg.getUserId(), "Your registration for \"" + event.getName() + "\" was REJECTED." + note);
        return toResponse(reg);
    }

    /** Scan at the door: the ticket must be CONFIRMED, belong to this event and not be used before. */
    @Transactional
    public RegistrationResponse checkIn(Long organizerId, Long eventId, String ticketCode) {
        ownedEvent(organizerId, eventId);
        Registration reg = registrations.findByTicketCode(ticketCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket code not found."));
        if (!reg.getEventId().equals(eventId)) {
            throw new ConflictException("This ticket is for another event.");
        }
        if (reg.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new ConflictException("This ticket is not confirmed (status: " + reg.getStatus() + ").");
        }
        if (reg.getCheckedInAt() != null) {
            throw new ConflictException("This ticket was already used at " + reg.getCheckedInAt() + ".");
        }
        // one UPDATE ... WHERE checked_in_at IS NULL: safe when an usher scans the same ticket at the same time
        int changed = registrations.markCheckedIn(reg.getId(), organizerId, LocalDateTime.now(),
                RegistrationStatus.CONFIRMED);
        if (changed == 0) {
            throw new ConflictException("This ticket was just checked in by someone else.");
        }
        return toResponse(registrations.findById(reg.getId()).orElseThrow());
    }

    /**
     * Public check of a ticket, for the page opened by scanning its QR code.
     * Shows whether it is valid and paid, what it is for, and whether the holder can now rate the event.
     */
    @Transactional(readOnly = true)
    public TicketCheckResponse checkTicket(String ticketCode) {
        Registration reg = registrations.findByTicketCode(ticketCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("No ticket has this code."));
        RegistrationResponse full = toResponse(reg);
        Event event = events.findById(reg.getEventId()).orElse(null);

        boolean valid = reg.getStatus() == RegistrationStatus.CONFIRMED;
        boolean paid = valid && reg.getTotalAmount().signum() > 0;
        return new TicketCheckResponse(reg.getTicketCode(), reg.getStatus(), valid, paid, reg.getTotalAmount(),
                shortName(full.participantName()), reg.getEventId(), full.eventName(),
                event == null ? null : event.getStartDateTime(),
                event == null ? null : event.getEndDateTime(),
                event == null || event.getVenue() == null ? null : event.getVenue().getName(),
                full.items(), reg.getCheckedInAt(), valid && reg.getCheckedInAt() != null);
    }

    /** "Mariam Samir Zeinhom" -> "Mariam Z." so a scanned ticket does not show the full name. */
    private static String shortName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Ticket holder";
        String[] parts = fullName.trim().split("\\s+");
        return parts.length == 1 ? parts[0] : parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }

    /** The organizer dashboard numbers (same as the event_stats view of the database). */
    @Transactional(readOnly = true)
    public List<EventStatsResponse> stats(Long organizerId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        List<EventStatsResponse> result = new ArrayList<>();
        for (Event event : events.findByOrganizerIdOrderByStartDateTimeAsc(organizerId)) {
            int confirmedTickets = 0;
            int pending = 0;
            int checkedIn = 0;
            for (Registration r : registrations.findByEventIdOrderByIdAsc(event.getId())) {
                if (r.getStatus() == RegistrationStatus.CONFIRMED) {
                    for (RegistrationItem item : r.getItems()) {
                        confirmedTickets += item.getQuantity();
                    }
                }
                if (r.getStatus() == RegistrationStatus.PENDING) pending++;
                if (r.getCheckedInAt() != null) checkedIn++;
            }
            result.add(new EventStatsResponse(event.getId(), event.getName(), event.getStatus(),
                    event.getCapacity(), confirmedTickets, pending, checkedIn));
        }
        return result;
    }

    // ---------- helpers ----------

    /** The user must be an active organizer and the event must belong to him. */
    private Event ownedEvent(Long organizerId, Long eventId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        return events.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }

    private Registration ownedRegistration(Long organizerId, Long registrationId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        Registration reg = registrations.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration " + registrationId + " was not found."));
        ownedEvent(organizerId, reg.getEventId());
        return reg;
    }

    private RegistrationResponse toResponse(Registration reg) {
        Event event = events.findById(reg.getEventId()).orElse(null);
        String eventName = event == null ? "(deleted event)" : event.getName();

        Map<Long, String> ticketNames = new HashMap<>();
        if (event != null) {
            for (TicketCategory t : event.getTickets()) {
                ticketNames.put(t.getId(), t.getName());
            }
        }
        User participant = userService.get(reg.getUserId());

        List<RegistrationItemResponse> items = reg.getItems().stream()
                .map(i -> new RegistrationItemResponse(i.getTicketCategoryId(),
                        ticketNames.getOrDefault(i.getTicketCategoryId(), "(removed ticket)"),
                        i.getQuantity(), i.getUnitPrice()))
                .toList();

        return new RegistrationResponse(reg.getId(), reg.getEventId(), eventName, reg.getUserId(),
                participant.getFullName(), participant.getEmail(), reg.getStatus(), reg.getTicketCode(),
                reg.getTotalAmount(), items, reg.getDecidedAt(), reg.getCheckedInAt(), reg.getCreatedAt());
    }
}
