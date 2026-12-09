package com.eventsapp.feedback.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.feedback.dto.FeedbackFormResponse;
import com.eventsapp.feedback.dto.FeedbackFormResponse.Question;
import com.eventsapp.feedback.dto.FeedbackFormResponse.RatingOption;
import com.eventsapp.feedback.dto.FeedbackFormResponse.Section;
import com.eventsapp.feedback.dto.FeedbackRequest;
import com.eventsapp.feedback.dto.FeedbackResponse;
import com.eventsapp.feedback.dto.FeedbackStatsResponse;
import com.eventsapp.feedback.model.Feedback;
import com.eventsapp.feedback.model.RatingLevel;
import com.eventsapp.feedback.repository.FeedbackRepository;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The "Rate Your Experience!" feedback.
 * A user sends part A (event & organizer), part B (website) or both. Part A needs a confirmed ticket that was
 * checked in at the event (the user attended), and only one event feedback per user per event is kept.
 * Only the author can edit or delete a feedback.
 */
@Service
public class FeedbackService {

    private static final int MAX_COMMENT = 1000;

    private final FeedbackRepository feedback;
    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final UserService userService;

    public FeedbackService(FeedbackRepository feedback, EventRepository events,
                           RegistrationRepository registrations, UserService userService) {
        this.feedback = feedback;
        this.events = events;
        this.registrations = registrations;
        this.userService = userService;
    }

    // ---------- the form ----------

    /** Title, questions and star scale, so the frontend does not have to hard-code them. */
    public FeedbackFormResponse form() {
        List<RatingOption> scale = new ArrayList<>();
        for (RatingLevel level : RatingLevel.values()) {
            scale.add(new RatingOption(level.getStars(), level.getLabel()));
        }
        Section event = new Section("event", "Event & Organizer Experience", List.of(
                new Question("eventRating", "How would you rate your experience at the event?", "RATING", true),
                new Question("organizerRating", "How would you rate the organizer's management and organization?", "RATING", true),
                new Question("eventComment", "What did you like or dislike about the event?", "TEXT", false),
                new Question("organizerComment", "Written comments (optional)", "TEXT", false)));
        Section website = new Section("website", "Website Experience", List.of(
                new Question("websiteRating", "How would you rate your experience using our website?", "RATING", true),
                new Question("bookingEaseRating", "Was booking your tickets easy?", "RATING", true),
                new Question("navigationRating", "Was the website easy to navigate?", "RATING", true),
                new Question("websiteComment", "Written comments or suggestions (optional)", "TEXT", false)));
        return new FeedbackFormResponse("Rate Your Experience!", List.of(event, website), scale);
    }

    // ---------- the author ----------

    @Transactional
    public FeedbackResponse submit(Long userId, FeedbackRequest request) {
        User user = activeUser(userId);
        if (request == null) {
            throw new BadRequestException("The feedback form is empty.");
        }
        Long eventId = request.eventId();
        Feedback entry = new Feedback(userId, eventId);

        if (eventId != null) {
            Event event = events.findById(eventId)
                    .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
            checkCanRateEvent(userId, event);
            if (feedback.existsByUserIdAndEventId(userId, eventId)) {
                throw new ConflictException("You already sent feedback for this event. Edit it instead.");
            }
        }
        fill(entry, request);
        entry = feedback.save(entry);
        return toResponse(entry, user);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> mine(Long userId) {
        User user = activeUser(userId);
        return feedback.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(f -> toResponse(f, user))
                .toList();
    }

    /** The event of a feedback cannot be changed: delete it and send a new one instead. */
    @Transactional
    public FeedbackResponse update(Long userId, Long feedbackId, FeedbackRequest request) {
        User user = activeUser(userId);
        Feedback entry = owned(userId, feedbackId);
        if (request == null) {
            throw new BadRequestException("The feedback form is empty.");
        }
        if (request.eventId() != null && !request.eventId().equals(entry.getEventId())) {
            throw new BadRequestException("The event of a feedback cannot be changed.");
        }
        fill(entry, new FeedbackRequest(entry.getEventId(), request.eventRating(), request.organizerRating(),
                request.eventComment(), request.organizerComment(), request.websiteRating(),
                request.bookingEaseRating(), request.navigationRating(), request.websiteComment()));
        entry = feedback.save(entry);
        return toResponse(entry, user);
    }

    @Transactional
    public void delete(Long userId, Long feedbackId) {
        activeUser(userId);
        feedback.delete(owned(userId, feedbackId));
    }

    // ---------- lists and numbers ----------

    @Transactional(readOnly = true)
    public List<FeedbackResponse> forEvent(Long eventId) {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        return feedback.findByEventIdOrderByCreatedAtDesc(eventId).stream()
                .map(f -> FeedbackResponse.from(f, userName(f.getUserId()), event.getName()))
                .toList();
    }

    /** Every answer that rated the website, general or sent together with an event feedback. */
    @Transactional(readOnly = true)
    public List<FeedbackResponse> website() {
        return feedback.findByWebsiteRatingIsNotNullOrderByCreatedAtDesc().stream()
                .map(f -> FeedbackResponse.from(f, userName(f.getUserId()), eventName(f.getEventId())))
                .toList();
    }

    /** The averages of the whole website (eventId null) or of one event, and the number of feedbacks. */
    @Transactional(readOnly = true)
    public FeedbackStatsResponse stats(Long eventId) {
        Object[] row;
        long eventCount;
        long websiteCount;
        if (eventId == null) {
            row = feedback.averagesForAll().get(0);
            eventCount = feedback.countByEventIdIsNotNull();
            websiteCount = feedback.countByWebsiteRatingIsNotNull();
        } else {
            if (!events.existsById(eventId)) {
                throw new ResourceNotFoundException("Event " + eventId + " was not found.");
            }
            row = feedback.averagesForEvent(eventId).get(0);
            List<Feedback> list = feedback.findByEventIdOrderByCreatedAtDesc(eventId);
            eventCount = list.size();
            websiteCount = list.stream().filter(Feedback::hasWebsitePart).count();
        }
        return new FeedbackStatsResponse(eventId,
                round(row[0]), round(row[1]), round(row[2]), round(row[3]), round(row[4]),
                ((Number) row[5]).longValue(), eventCount, websiteCount);
    }

    // ---------- rules ----------

    /** Puts the answers in the entity after checking every rule of the form. */
    private void fill(Feedback entry, FeedbackRequest r) {
        boolean anyEvent = r.eventRating() != null || r.organizerRating() != null
                || hasText(r.eventComment()) || hasText(r.organizerComment());
        boolean anyWebsite = r.websiteRating() != null || r.bookingEaseRating() != null
                || r.navigationRating() != null || hasText(r.websiteComment());

        if (r.eventId() == null && anyEvent) {
            throw new BadRequestException("Event and organizer ratings need an eventId.");
        }
        if (r.eventId() == null && !anyWebsite) {
            throw new BadRequestException("General website feedback needs the website ratings.");
        }
        if (r.eventId() != null) {
            // part A is required whenever the feedback belongs to an event
            requireRating(r.eventRating(), "eventRating");
            requireRating(r.organizerRating(), "organizerRating");
            entry.setEventPart(r.eventRating(), r.organizerRating(),
                    clean(r.eventComment(), "eventComment"), clean(r.organizerComment(), "organizerComment"));
        } else {
            entry.setEventPart(null, null, null, null);
        }
        if (anyWebsite) {
            requireRating(r.websiteRating(), "websiteRating");
            requireRating(r.bookingEaseRating(), "bookingEaseRating");
            requireRating(r.navigationRating(), "navigationRating");
            entry.setWebsitePart(r.websiteRating(), r.bookingEaseRating(), r.navigationRating(),
                    clean(r.websiteComment(), "websiteComment"));
        } else {
            entry.setWebsitePart(null, null, null, null);
        }
    }

    /**
     * Only people who went to the event can rate it: a confirmed ticket that was checked in,
     * or a confirmed ticket for an event whose date has passed (same rule as AttendedEventsService).
     */
    private void checkCanRateEvent(Long userId, Event event) {
        boolean ended = AttendedEventsService.hasEnded(event, LocalDateTime.now());
        boolean attended = registrations.findByUserIdOrderByIdDesc(userId).stream()
                .anyMatch(r -> event.getId().equals(r.getEventId())
                        && r.getStatus() == RegistrationStatus.CONFIRMED
                        && (r.getCheckedInAt() != null || ended));
        if (!attended) {
            throw new ForbiddenException("You can rate this event after it has ended.");
        }
    }

    private static void requireRating(Integer stars, String field) {
        if (stars == null) {
            throw new BadRequestException(field + " is required (1-5 stars).");
        }
        RatingLevel.of(stars); // 400 if it is not 1-5
    }

    /** Trims a comment, turns "" into null and checks the length. */
    private static String clean(String text, String field) {
        if (!hasText(text)) return null;
        String trimmed = text.trim();
        if (trimmed.length() > MAX_COMMENT) {
            throw new BadRequestException(field + " must be at most " + MAX_COMMENT + " characters.");
        }
        return trimmed;
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }

    private static Double round(Object value) {
        if (value == null) return null;
        return Math.round(((Number) value).doubleValue() * 100) / 100.0;
    }

    // ---------- helpers ----------

    private User activeUser(Long userId) {
        User user = userService.get(userId);
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Contact the admin.");
        }
        return user;
    }

    /** 404 if it does not exist, 403 if it belongs to another user. */
    private Feedback owned(Long userId, Long feedbackId) {
        Feedback entry = feedback.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback " + feedbackId + " was not found."));
        if (!entry.getUserId().equals(userId)) {
            throw new ForbiddenException("You can only edit or delete your own feedback.");
        }
        return entry;
    }

    private FeedbackResponse toResponse(Feedback f, User author) {
        return FeedbackResponse.from(f, author.getFullName(), eventName(f.getEventId()));
    }

    private String userName(Long userId) {
        return userService.get(userId).getFullName();
    }

    private String eventName(Long eventId) {
        if (eventId == null) return null;
        return events.findById(eventId).map(Event::getName).orElse("(deleted event)");
    }
}
