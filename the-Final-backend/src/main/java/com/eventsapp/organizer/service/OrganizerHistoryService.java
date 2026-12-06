package com.eventsapp.organizer.service;

import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.feedback.repository.FeedbackRepository;
import com.eventsapp.organizer.dto.FinishedEventResponse;
import com.eventsapp.organizer.dto.OrganizerProfileResponse;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.user.model.Organizer;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** The public organizer page: his details and his finished concerts only. */
@Service
public class OrganizerHistoryService {

    private final EventRepository events;
    private final EventService eventService;
    private final FeedbackRepository feedback;
    private final UserService userService;
    private final OrganizerRepository organizers;

    public OrganizerHistoryService(EventRepository events, EventService eventService,
                                   FeedbackRepository feedback, UserService userService,
                                   OrganizerRepository organizers) {
        this.events = events;
        this.eventService = eventService;
        this.feedback = feedback;
        this.userService = userService;
        this.organizers = organizers;
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse profile(Long organizerId) {
        User user = publicOrganizer(organizerId);
        Organizer details = organizers.findById(organizerId).orElse(null);

        List<Long> finishedIds = finishedEvents(organizerId).stream().map(Event::getId).toList();
        Double average = null;
        long ratingCount = 0;
        if (!finishedIds.isEmpty()) {
            Object[] row = feedback.organizerAverage(finishedIds).get(0);
            average = round(row[0]);
            ratingCount = ((Number) row[1]).longValue();
        }
        return new OrganizerProfileResponse(organizerId, user.getFullName(),
                details == null ? null : details.getOrganizationName(),
                details == null ? null : details.getDepartment(),
                details == null ? null : details.getBio(),
                finishedIds.size(), average, ratingCount);
    }

    /** Finished concerts only. Pending, rejected, drafts and upcoming events are never included. */
    @Transactional(readOnly = true)
    public List<FinishedEventResponse> publicHistory(Long organizerId) {
        publicOrganizer(organizerId);
        return finishedEvents(organizerId).stream().map(this::toFinished).toList();
    }

    // ---------- helpers ----------

    /** PUBLISHED (approved) and already ended, newest first. */
    private List<Event> finishedEvents(Long organizerId) {
        LocalDateTime now = LocalDateTime.now();
        return events.findByOrganizerIdOrderByStartDateTimeAsc(organizerId).stream()
                .filter(e -> e.getStatus() == EventStatus.PUBLISHED && e.getEndDateTime().isBefore(now))
                .sorted(Comparator.comparing(Event::getEndDateTime).reversed())
                .toList();
    }

    private FinishedEventResponse toFinished(Event e) {
        Object[] row = feedback.averagesForEvent(e.getId()).get(0);
        return new FinishedEventResponse(eventService.toResponse(e),
                round(row[0]), round(row[1]), ((Number) row[5]).longValue());
    }

    /** 404 unless this id belongs to an active organizer. */
    private User publicOrganizer(Long organizerId) {
        User user = userService.get(organizerId);
        if (user.getRole() != Role.ORGANIZER || !user.isActive()) {
            throw new ResourceNotFoundException("Organizer " + organizerId + " was not found.");
        }
        return user;
    }

    private static Double round(Object value) {
        if (value == null) return null;
        return Math.round(((Number) value).doubleValue() * 100) / 100.0;
    }
}