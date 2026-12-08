package com.eventsapp.admin.service;

import com.eventsapp.admin.dto.EventReviewResponse;
import com.eventsapp.admin.dto.OrganizerResponse;
import com.eventsapp.admin.dto.PromoteOrganizerRequest;
import com.eventsapp.admin.dto.ReportResponse;
import com.eventsapp.admin.model.Decision;
import com.eventsapp.admin.model.EventReview;
import com.eventsapp.admin.repository.EventReviewRepository;
import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.common.util.InputValidator;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.organizer.service.EventService;
import com.eventsapp.profile.service.SocialActionsService;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.dto.UserResponse;
import com.eventsapp.user.model.Organizer;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** Everything the admin dashboard does. Every method first checks that adminId really is an active ADMIN. */
@Service
public class AdminService {

    private final EventRepository events;
    private final EventReviewRepository reviews;
    private final UserRepository users;
    private final OrganizerRepository organizers;
    private final RegistrationRepository registrations;
    private final EventService eventService;
    private final UserService userService;
    private final NotificationService notifications;
    private final SocialActionsService social;

    public AdminService(EventRepository events, EventReviewRepository reviews, UserRepository users,
                        OrganizerRepository organizers, RegistrationRepository registrations,
                        EventService eventService, UserService userService, NotificationService notifications,
                        SocialActionsService social) {
        this.events = events;
        this.reviews = reviews;
        this.users = users;
        this.organizers = organizers;
        this.registrations = registrations;
        this.eventService = eventService;
        this.userService = userService;
        this.notifications = notifications;
        this.social = social;
    }

    // ---------- viewing events ----------

    /** Every event, or only the events with one status (status = PENDING_REVIEW gives the requests waiting for the admin). */
    @Transactional(readOnly = true)
    public List<EventResponse> listEvents(Long adminId, EventStatus status) {
        userService.requireRole(adminId, Role.ADMIN);
        List<Event> list = status == null
                ? events.findAllByOrderByStartDateTimeAsc()
                : events.findByStatusOrderByStartDateTimeAsc(status);
        return list.stream().map(eventService::toResponse).toList();
    }

    /** Opens one event so the admin can read it. */
    @Transactional(readOnly = true)
    public EventResponse getEvent(Long adminId, Long eventId) {
        userService.requireRole(adminId, Role.ADMIN);
        return eventService.toResponse(findEvent(eventId));
    }

    @Transactional(readOnly = true)
    public List<EventReviewResponse> getReviews(Long adminId, Long eventId) {
        userService.requireRole(adminId, Role.ADMIN);
        findEvent(eventId);
        return reviews.findByEventIdOrderByReviewedAtAscIdAsc(eventId).stream()
                .map(EventReviewResponse::from)
                .toList();
    }

    // ---------- decisions ----------

    /** Approve = approve + publish on the homepage. */
    @Transactional
    public EventResponse approveEvent(Long adminId, Long eventId, String feedback) {
        userService.requireRole(adminId, Role.ADMIN);
        Event event = requirePendingReview(eventId);
        reviews.save(new EventReview(eventId, adminId, Decision.APPROVED, nullIfBlank(feedback)));
        event.publish();
        event.setAdminFeedback(nullIfBlank(feedback));
        events.save(event);
        notifications.send(event.getOrganizerId(),
                "Your event \"" + event.getName() + "\" was APPROVED and is now published." + noteText(feedback));
        social.notifyFollowers(event.getOrganizerId(), event.getName());
        return eventService.toResponse(event);
    }

    @Transactional
    public EventResponse rejectEvent(Long adminId, Long eventId, String reason) {
        userService.requireRole(adminId, Role.ADMIN);
        requireText(reason, "A rejection reason is required.");
        Event event = requirePendingReview(eventId);
        reviews.save(new EventReview(eventId, adminId, Decision.REJECTED, reason.trim()));
        event.setStatus(EventStatus.REJECTED);
        event.setAdminFeedback(reason.trim());
        events.save(event);
        notifications.send(event.getOrganizerId(),
                "Your event \"" + event.getName() + "\" was REJECTED. Reason: " + reason.trim());
        return eventService.toResponse(event);
    }

    /** Send it back: the organizer must change the things listed in the feedback. */
    @Transactional
    public EventResponse requestRevision(Long adminId, Long eventId, String feedback) {
        userService.requireRole(adminId, Role.ADMIN);
        requireText(feedback, "Please write what the organizer must change.");
        Event event = requirePendingReview(eventId);
        reviews.save(new EventReview(eventId, adminId, Decision.REVISION_REQUESTED, feedback.trim()));
        event.setStatus(EventStatus.REVISION_REQUIRED);
        event.setAdminFeedback(feedback.trim());
        events.save(event);
        notifications.send(event.getOrganizerId(),
                "Your event \"" + event.getName() + "\" needs changes. Admin says: " + feedback.trim());
        return eventService.toResponse(event);
    }

    /** Takes an event off the homepage and returns it to the organizer as DRAFT. */
    @Transactional
    public EventResponse unpublishEvent(Long adminId, Long eventId, String reason) {
        userService.requireRole(adminId, Role.ADMIN);
        Event event = findEvent(eventId);
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ConflictException("Only PUBLISHED events can be unpublished (this one is " + event.getStatus() + ").");
        }
        event.unpublish();
        event.setAdminFeedback(nullIfBlank(reason));
        events.save(event);
        notifications.send(event.getOrganizerId(),
                "Your event \"" + event.getName() + "\" was removed from the homepage." + noteText(reason));
        return eventService.toResponse(event);
    }

    // ---------- users and organizers ----------

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Long adminId) {
        userService.requireRole(adminId, Role.ADMIN);
        return users.findAllByOrderByIdAsc().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse setUserActive(Long adminId, Long userId, boolean active) {
        userService.requireRole(adminId, Role.ADMIN);
        User target = userService.get(userId);
        if (target.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Admin accounts cannot be deactivated.");
        }
        target.setActive(active);
        return UserResponse.from(users.save(target));
    }

    /**
     * The admin approves a person (who already signed up) as an organizer.
     * The user's role becomes ORGANIZER and a row is added to the "organizers" table.
     */
    @Transactional
    public OrganizerResponse promoteToOrganizer(Long adminId, PromoteOrganizerRequest request) {
        userService.requireRole(adminId, Role.ADMIN);
        String email = InputValidator.requireValidEmail(request.email());

        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account with this email. The person must sign up first."));
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("This email belongs to an admin account.");
        }
        if (user.getRole() == Role.ORGANIZER || organizers.existsById(user.getId())) {
            throw new ConflictException("This user is already an organizer.");
        }

        user.setRole(Role.ORGANIZER);
        users.save(user);
        Organizer organizer = organizers.save(new Organizer(user.getId(), request.organizationName().trim(),
                blankToNull(request.department()), blankToNull(request.bio()), adminId));

        notifications.send(user.getId(),
                "The admin approved you as an event organizer. Log out and log in again to open the organizer page.");
        return toOrganizerResponse(user, organizer);
    }

    @Transactional(readOnly = true)
    public List<OrganizerResponse> listOrganizers(Long adminId) {
        userService.requireRole(adminId, Role.ADMIN);
        List<OrganizerResponse> result = new ArrayList<>();
        for (Organizer organizer : organizers.findAllByOrderByUserIdAsc()) {
            result.add(toOrganizerResponse(userService.get(organizer.getUserId()), organizer));
        }
        return result;
    }

    // ---------- reports ----------

    @Transactional(readOnly = true)
    public ReportResponse viewReports(Long adminId) {
        userService.requireRole(adminId, Role.ADMIN);
        return new ReportResponse(
                events.count(),
                events.countByStatus(EventStatus.DRAFT),
                events.countByStatus(EventStatus.PENDING_REVIEW),
                events.countByStatus(EventStatus.REVISION_REQUIRED),
                events.countByStatus(EventStatus.REJECTED),
                events.countByStatus(EventStatus.PUBLISHED),
                events.countByStatus(EventStatus.CANCELLED),
                users.count(),
                users.countByRole(Role.ADMIN),
                users.countByRole(Role.ORGANIZER),
                users.countByRole(Role.PARTICIPANT),
                reviews.count(),
                registrations.count());
    }

    // ---------- helpers ----------

    private Event findEvent(Long eventId) {
        return events.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }

    private Event requirePendingReview(Long eventId) {
        Event event = findEvent(eventId);
        if (event.getStatus() != EventStatus.PENDING_REVIEW) {
            throw new ConflictException("This event is not waiting for review (status: " + event.getStatus() + ").");
        }
        return event;
    }

    private OrganizerResponse toOrganizerResponse(User user, Organizer organizer) {
        return new OrganizerResponse(user.getId(), user.getFullName(), user.getEmail(), user.isActive(),
                organizer.getOrganizationName(), organizer.getDepartment(), organizer.getBio(),
                organizer.getApprovedBy(), organizer.getApprovedAt());
    }

    private void requireText(String text, String message) {
        if (text == null || text.trim().isEmpty()) throw new BadRequestException(message);
    }

    private String nullIfBlank(String text) {
        return (text == null || text.trim().isEmpty()) ? null : text.trim();
    }

    private String blankToNull(String text) {
        return nullIfBlank(text);
    }

    private String noteText(String note) {
        return (note == null || note.trim().isEmpty()) ? "" : " Note: " + note.trim();
    }
}
