package com.eventsapp.ticket.service;

import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads a booking with its event and attendee, and checks it may get an e-ticket / calendar event. */
@Service
public class TicketInfoService {

    private final RegistrationRepository registrations;
    private final EventRepository events;
    private final UserService userService;

    public TicketInfoService(RegistrationRepository registrations, EventRepository events, UserService userService) {
        this.registrations = registrations;
        this.events = events;
        this.userService = userService;
    }

    /** For the participant: the booking must be his and CONFIRMED (404 / 409 otherwise). */
    @Transactional(readOnly = true)
    public TicketInfo forParticipant(Long participantId, Long registrationId) {
        userService.requireRole(participantId, Role.PARTICIPANT);
        Registration reg = registrations.findById(registrationId)
                .filter(r -> r.getUserId().equals(participantId))
                .orElseThrow(() -> new ResourceNotFoundException("Registration " + registrationId + " was not found."));
        return build(reg);
    }

    /** Used when a booking was just confirmed (no owner check, the system sends the ticket itself). */
    @Transactional(readOnly = true)
    public TicketInfo forRegistration(Long registrationId) {
        Registration reg = registrations.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration " + registrationId + " was not found."));
        return build(reg);
    }

    private TicketInfo build(Registration reg) {
        if (reg.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new ConflictException("The e-ticket is ready once the booking is confirmed (now: " + reg.getStatus() + ").");
        }
        Event event = events.findById(reg.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("The event of this booking was not found."));
        User attendee = userService.get(reg.getUserId());

        Map<Long, String> names = new HashMap<>();
        for (TicketCategory t : event.getTickets()) {
            names.put(t.getId(), t.getName());
        }
        List<TicketInfo.Line> lines = new ArrayList<>();
        for (RegistrationItem item : reg.getItems()) {
            lines.add(new TicketInfo.Line(names.getOrDefault(item.getTicketCategoryId(), "Ticket"),
                    item.getQuantity(), item.getUnitPrice()));
        }
        String venueName = event.getVenue() == null ? null : event.getVenue().getName();
        String venueLocation = event.getVenue() == null ? null : event.getVenue().getLocation();

        return new TicketInfo(reg.getId(), reg.getTicketCode(), event.getId(), event.getName(), event.getAbout(),
                event.getStartDateTime(), event.getEndDateTime(), venueName, venueLocation,
                attendee.getId(), attendee.getFullName(), attendee.getEmail(), lines, reg.getTotalAmount());
    }
}
