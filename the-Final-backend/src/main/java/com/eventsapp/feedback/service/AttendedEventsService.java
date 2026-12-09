package com.eventsapp.feedback.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.feedback.dto.AttendedEventResponse;
import com.eventsapp.feedback.dto.QuickFeedbackRequest;
import com.eventsapp.feedback.model.Feedback;
import com.eventsapp.feedback.model.RatingLevel;
import com.eventsapp.feedback.repository.FeedbackRepository;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * "Rate the events you went to" on the My feedback page.
 * An event counts as attended when the user has a CONFIRMED ticket and the event date has passed
 * (its end time, or its start time if it has no end). No QR scan is needed.
 * The short form has one rating and one text: the rating is saved as both the event and the
 * organizer rating (the feedback table needs both), and the text as the event comment.
 */
@Service
public class AttendedEventsService {

    private static final int MAX_COMMENT = 1000;

    private final RegistrationRepository registrations;
    private final EventRepository events;
    private final FeedbackRepository feedback;
    private final UserService userService;

    public AttendedEventsService(RegistrationRepository registrations, EventRepository events,
                                 FeedbackRepository feedback, UserService userService) {
        this.registrations = registrations;
        this.events = events;
        this.feedback = feedback;
        this.userService = userService;
    }

    /** True when the event is over (end time, or start time if there is no end, is in the past). */
    public static boolean hasEnded(Event event, LocalDateTime now) {
        LocalDateTime end = event.getEndDateTime() != null ? event.getEndDateTime() : event.getStartDateTime();
        return end != null && end.isBefore(now) && event.getStatus() != EventStatus.CANCELLED;
    }

    /** Past events of this user, newest first, each with their rating if they gave one. */
    @Transactional(readOnly = true)
    public List<AttendedEventResponse> attended(Long userId) {
        activeUser(userId);
        LocalDateTime now = LocalDateTime.now();

        // one ticket per event is enough (the newest one)
        Map<Long, Registration> ticketByEvent = new LinkedHashMap<>();
        for (Registration r : registrations.findByUserIdOrderByIdDesc(userId)) {
            if (r.getStatus() == RegistrationStatus.CONFIRMED) {
                ticketByEvent.putIfAbsent(r.getEventId(), r);
            }
        }

        Map<Long, Feedback> feedbackByEvent = new HashMap<>();
        for (Feedback f : feedback.findByUserIdOrderByCreatedAtDesc(userId)) {
            if (f.getEventId() != null) {
                feedbackByEvent.putIfAbsent(f.getEventId(), f);
            }
        }

        return ticketByEvent.values().stream()
                .map(ticket -> events.findById(ticket.getEventId())
                        .filter(event -> hasEnded(event, now))
                        .map(event -> toResponse(event, ticket, feedbackByEvent.get(event.getId()))))
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(AttendedEventResponse::startDateTime,
                        Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())))
                .toList();
    }

    /** Saves the rating of one attended event: creates the feedback the first time, updates it after. */
    @Transactional
    public AttendedEventResponse rate(Long userId, Long eventId, QuickFeedbackRequest request) {
        activeUser(userId);
        if (request == null || request.rating() == null) {
            throw new BadRequestException("rating is required (1-5 stars).");
        }
        RatingLevel.of(request.rating()); // 400 if it is not 1-5
        String comment = clean(request.comment());

        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        Registration ticket = registrations.findByUserIdOrderByIdDesc(userId).stream()
                .filter(r -> eventId.equals(r.getEventId()) && r.getStatus() == RegistrationStatus.CONFIRMED)
                .findFirst()
                .orElseThrow(() -> new ForbiddenException("You can only rate events you have a confirmed ticket for."));
        if (!hasEnded(event, LocalDateTime.now())) {
            throw new ForbiddenException("You can rate this event after it has ended.");
        }

        Feedback entry = feedback.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(f -> eventId.equals(f.getEventId()))
                .findFirst()
                .orElseGet(() -> new Feedback(userId, eventId));

        // keep the organizer part if it was filled in on the full form before
        Integer organizerRating = entry.getOrganizerRating() != null ? entry.getOrganizerRating() : request.rating();
        entry.setEventPart(request.rating(), organizerRating, comment, entry.getOrganizerComment());
        entry = feedback.save(entry);

        return toResponse(event, ticket, entry);
    }

    // ---------- helpers ----------

    private AttendedEventResponse toResponse(Event event, Registration ticket, Feedback f) {
        return new AttendedEventResponse(
                event.getId(),
                event.getName(),
                event.getImagePath(),
                event.getVenue() != null ? event.getVenue().getName() : null,
                event.getStartDateTime(),
                event.getEndDateTime(),
                ticket.getTicketCode(),
                f != null ? f.getFeedbackId() : null,
                f != null ? f.getEventRating() : null,
                f != null ? f.getEventComment() : null);
    }

    private static String clean(String text) {
        if (text == null || text.isBlank()) return null;
        String trimmed = text.trim();
        if (trimmed.length() > MAX_COMMENT) {
            throw new BadRequestException("comment must be at most " + MAX_COMMENT + " characters.");
        }
        return trimmed;
    }

    private User activeUser(Long userId) {
        User user = userService.get(userId);
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Contact the admin.");
        }
        return user;
    }
}
