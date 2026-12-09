package com.eventsapp.usher.service;

import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import com.eventsapp.usher.dto.AssignedEventResponse;
import com.eventsapp.usher.dto.CheckInRecord;
import com.eventsapp.usher.dto.CheckInStatsResponse;
import com.eventsapp.usher.model.EventUsher;
import com.eventsapp.usher.repository.EventUsherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What the usher sees on the dashboard: my events, who already came in, and the numbers. */
@Service
public class CheckInDashboardService {

    private final UserService userService;
    private final UserRepository users;
    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final EventUsherRepository assignments;
    private final TicketScanService scanner;

    public CheckInDashboardService(UserService userService, UserRepository users, EventRepository events,
                                   RegistrationRepository registrations, EventUsherRepository assignments,
                                   TicketScanService scanner) {
        this.userService = userService;
        this.users = users;
        this.events = events;
        this.registrations = registrations;
        this.assignments = assignments;
        this.scanner = scanner;
    }

    /** The events this usher works at. */
    @Transactional(readOnly = true)
    public List<AssignedEventResponse> myEvents(Long usherId) {
        userService.requireRole(usherId, Role.USHER);
        List<AssignedEventResponse> result = new ArrayList<>();
        for (EventUsher a : assignments.findByUsherIdOrderByEventIdAsc(usherId)) {
            events.findById(a.getEventId()).ifPresent(e -> result.add(new AssignedEventResponse(
                    e.getId(), e.getName(), e.getStatus(), e.getStartDateTime(), e.getEndDateTime(),
                    e.getVenue() == null ? null : e.getVenue().getName(),
                    e.getVenue() == null ? null : e.getVenue().getLocation(),
                    a.getAssignedAt())));
        }
        return result;
    }

    /** Every ticket already checked in at this event (by any usher or the organizer), the latest first. */
    @Transactional(readOnly = true)
    public List<CheckInRecord> checkIns(Long usherId, Long eventId) {
        Event event = scanner.assignedEvent(usherId, eventId);
        return registrations.findByEventIdAndCheckedInAtIsNotNullOrderByCheckedInAtDesc(eventId).stream()
                .map(r -> new CheckInRecord(r.getId(), r.getTicketCode(), name(r.getUserId()),
                        TicketScanService.ticketLines(r, event), TicketScanService.attendees(r),
                        r.getCheckedInAt(), r.getCheckedInBy(),
                        r.getCheckedInBy() == null ? null : name(r.getCheckedInBy())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CheckInStatsResponse stats(Long usherId, Long eventId) {
        Event event = scanner.assignedEvent(usherId, eventId);
        return statsOf(event, usherId);
    }

    /** The numbers of every event this usher works at. */
    @Transactional(readOnly = true)
    public List<CheckInStatsResponse> allStats(Long usherId) {
        userService.requireRole(usherId, Role.USHER);
        List<CheckInStatsResponse> result = new ArrayList<>();
        for (EventUsher a : assignments.findByUsherIdOrderByEventIdAsc(usherId)) {
            events.findById(a.getEventId()).ifPresent(e -> result.add(statsOf(e, usherId)));
        }
        return result;
    }

    private CheckInStatsResponse statsOf(Event event, Long usherId) {
        List<Registration> valid = registrations.findByEventIdAndStatusIn(event.getId(),
                Set.of(RegistrationStatus.CONFIRMED));
        int tickets = valid.size();
        int checkedInTickets = 0;
        int people = 0;
        int checkedInPeople = 0;
        int mine = 0;
        for (Registration r : valid) {
            int count = TicketScanService.attendees(r);
            people += count;
            if (r.getCheckedInAt() != null) {
                checkedInTickets++;
                checkedInPeople += count;
                if (usherId.equals(r.getCheckedInBy())) mine++;
            }
        }
        int ushers = assignments.findByEventIdOrderByAssignedAtAsc(event.getId()).size();
        return new CheckInStatsResponse(event.getId(), event.getName(),
                tickets, checkedInTickets, tickets - checkedInTickets,
                people, checkedInPeople, people - checkedInPeople, ushers, mine);
    }

    private String name(Long userId) {
        return users.findById(userId).map(User::getFullName).orElse("(deleted user)");
    }
}
