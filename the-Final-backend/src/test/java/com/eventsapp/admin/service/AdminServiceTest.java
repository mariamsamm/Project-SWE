package com.eventsapp.admin.service;

import com.eventsapp.admin.dto.PromoteOrganizerRequest;
import com.eventsapp.admin.model.Decision;
import com.eventsapp.admin.model.EventReview;
import com.eventsapp.admin.repository.EventReviewRepository;
import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.organizer.service.EventService;
import com.eventsapp.profile.service.SocialActionsService;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Organizer;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked with Mockito) - the admin dashboard:
 * approve / reject / request changes on event requests, unpublish, deactivate users, promote organizers.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminServiceTest {

    private static final Long ADMIN_ID = 1L;
    private static final Long ORGANIZER_ID = 7L;
    private static final Long EVENT_ID = 5L;

    @Mock EventRepository events;
    @Mock EventReviewRepository reviews;
    @Mock UserRepository users;
    @Mock OrganizerRepository organizers;
    @Mock RegistrationRepository registrations;
    @Mock EventService eventService;
    @Mock UserService userService;
    @Mock NotificationService notifications;
    @Mock SocialActionsService social;

    @InjectMocks AdminService service;

    private Event event;

    @BeforeEach
    void setUp() {
        event = new Event();
        ReflectionTestUtils.setField(event, "id", EVENT_ID);
        event.setOrganizerId(ORGANIZER_ID);
        event.setName("Cairo Jazz Night");
        event.submit(); // PENDING_REVIEW
        when(events.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(organizers.save(any(Organizer.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static User user(Long id, Role role) {
        User u = new User("Abdelrahman", "boudy@eventhub.com", "hash", role, null, null);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    @DisplayName("Approve: the event is published, the review is saved and the organizer + followers are notified")
    void approve() {
        service.approveEvent(ADMIN_ID, EVENT_ID, "  Looks great ");

        assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
        assertThat(event.getAdminFeedback()).isEqualTo("Looks great");
        ArgumentCaptor<EventReview> review = ArgumentCaptor.forClass(EventReview.class);
        verify(reviews).save(review.capture());
        assertThat(review.getValue().getDecision()).isEqualTo(Decision.APPROVED);
        verify(notifications).send(eq(ORGANIZER_ID), contains("APPROVED"));
        verify(social).notifyFollowers(ORGANIZER_ID, "Cairo Jazz Night");
    }

    @Test
    @DisplayName("Reject: a reason is required")
    void rejectNeedsReason() {
        assertThatThrownBy(() -> service.rejectEvent(ADMIN_ID, EVENT_ID, "   "))
                .isInstanceOf(BadRequestException.class);
        assertThat(event.getStatus()).isEqualTo(EventStatus.PENDING_REVIEW);
    }

    @Test
    @DisplayName("Reject with a reason sets REJECTED and tells the organizer why")
    void reject() {
        service.rejectEvent(ADMIN_ID, EVENT_ID, "Missing venue photos");

        assertThat(event.getStatus()).isEqualTo(EventStatus.REJECTED);
        verify(notifications).send(eq(ORGANIZER_ID), contains("Missing venue photos"));
    }

    @Test
    @DisplayName("Request changes sets REVISION_REQUIRED")
    void requestRevision() {
        service.requestRevision(ADMIN_ID, EVENT_ID, "Lower the VIP price");

        assertThat(event.getStatus()).isEqualTo(EventStatus.REVISION_REQUIRED);
        assertThat(event.getAdminFeedback()).isEqualTo("Lower the VIP price");
    }

    @Test
    @DisplayName("An event that is not waiting for review cannot be approved")
    void approveNotPending() {
        event.publish();

        assertThatThrownBy(() -> service.approveEvent(ADMIN_ID, EVENT_ID, null))
                .isInstanceOf(ConflictException.class);
        verify(reviews, never()).save(any());
    }

    @Test
    @DisplayName("Only a PUBLISHED event can be unpublished; it goes back to DRAFT")
    void unpublish() {
        assertThatThrownBy(() -> service.unpublishEvent(ADMIN_ID, EVENT_ID, null))
                .isInstanceOf(ConflictException.class);

        event.publish();
        service.unpublishEvent(ADMIN_ID, EVENT_ID, "Wrong date");
        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
    }

    @Test
    @DisplayName("A non-admin cannot use the admin actions")
    void notAnAdmin() {
        when(userService.requireRole(ORGANIZER_ID, Role.ADMIN))
                .thenThrow(new ForbiddenException("This action is only for users with the role ADMIN."));

        assertThatThrownBy(() -> service.approveEvent(ORGANIZER_ID, EVENT_ID, null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Admin accounts cannot be deactivated, other users can")
    void deactivateUsers() {
        when(userService.get(2L)).thenReturn(user(2L, Role.ADMIN));
        when(userService.get(20L)).thenReturn(user(20L, Role.PARTICIPANT));

        assertThatThrownBy(() -> service.setUserActive(ADMIN_ID, 2L, false))
                .isInstanceOf(ForbiddenException.class);
        assertThat(service.setUserActive(ADMIN_ID, 20L, false).active()).isFalse();
    }

    @Test
    @DisplayName("Promote: a participant becomes an ORGANIZER and is notified")
    void promote() {
        User participant = user(20L, Role.PARTICIPANT);
        when(users.findByEmailIgnoreCase("boudy@eventhub.com")).thenReturn(Optional.of(participant));

        service.promoteToOrganizer(ADMIN_ID,
                new PromoteOrganizerRequest("Boudy@EventHub.com", " NU Music Club ", "", null));

        assertThat(participant.getRole()).isEqualTo(Role.ORGANIZER);
        ArgumentCaptor<Organizer> saved = ArgumentCaptor.forClass(Organizer.class);
        verify(organizers).save(saved.capture());
        assertThat(saved.getValue().getOrganizationName()).isEqualTo("NU Music Club");
        verify(notifications).send(eq(20L), any());
    }

    @Test
    @DisplayName("Promote: an unknown email (not signed up) gives 404, an existing organizer gives 409")
    void promoteErrors() {
        when(users.findByEmailIgnoreCase("nobody@eventhub.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.promoteToOrganizer(ADMIN_ID,
                new PromoteOrganizerRequest("nobody@eventhub.com", "Club", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        when(users.findByEmailIgnoreCase("boudy@eventhub.com")).thenReturn(Optional.of(user(20L, Role.ORGANIZER)));
        assertThatThrownBy(() -> service.promoteToOrganizer(ADMIN_ID,
                new PromoteOrganizerRequest("boudy@eventhub.com", "Club", null, null)))
                .isInstanceOf(ConflictException.class);
    }
}
