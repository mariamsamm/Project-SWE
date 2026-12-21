package com.eventsapp.profile.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.testsupport.FakeJdbc;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** UNIT TEST (database faked) - the "Interested" and "Follow" buttons, and the message followers get. */
@ExtendWith(MockitoExtension.class)
class SocialActionsServiceTest {

    private static final Long USER_ID = 20L;
    private static final Long ORGANIZER_ID = 7L;
    private static final Long EVENT_ID = 1L;

    @Mock UserService users;
    @Mock NotificationService notifications;

    private final FakeJdbc jdbc = new FakeJdbc();
    private SocialActionsService service;

    @BeforeEach
    void setUp() {
        service = new SocialActionsService(jdbc, users, notifications);
    }

    @Test
    @DisplayName("Interested: a published event is saved")
    void interested() {
        jdbc.answer("SELECT COUNT(*) FROM events", 1);

        service.addInterest(USER_ID, EVENT_ID);

        assertThat(jdbc.updates("INTO event_interests").get(0).args()).isEqualTo(List.of(USER_ID, EVENT_ID));
    }

    @Test
    @DisplayName("Interested: an event that isn't published gives 404 and saves nothing")
    void interestedInHiddenEvent() {
        jdbc.answer("SELECT COUNT(*) FROM events", 0);

        assertThatThrownBy(() -> service.addInterest(USER_ID, EVENT_ID)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(jdbc.updates("INTO event_interests")).isEmpty();
    }

    @Test
    @DisplayName("Follow: an organizer can be followed")
    void follow() {
        jdbc.answer("SELECT COUNT(*) FROM organizers", 1);
        jdbc.answer("SELECT organizer_id FROM organizer_follows", List.of(ORGANIZER_ID));

        assertThat(service.follow(USER_ID, ORGANIZER_ID)).isEqualTo(List.of(ORGANIZER_ID));
        assertThat(jdbc.updates("INTO organizer_follows")).hasSize(1);
    }

    @Test
    @DisplayName("Follow: yourself (400) or someone who isn't an organizer (404) is refused")
    void followRefused() {
        jdbc.answer("SELECT COUNT(*) FROM organizers", 0);

        assertThatThrownBy(() -> service.follow(USER_ID, USER_ID)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.follow(USER_ID, 99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(jdbc.updates("INTO organizer_follows")).isEmpty();
    }

    @Test
    @DisplayName("A new event sends one notification to every follower")
    void notifyFollowers() {
        jdbc.answer("COALESCE(o.organization_name", List.of(Map.of("name", "Student Union")));
        jdbc.answer("SELECT user_id FROM organizer_follows", List.of(20L, 21L));

        service.notifyFollowers(ORGANIZER_ID, "Rock Night");

        String message = "New event from Student Union: \"Rock Night\" is now open for booking.";
        verify(notifications).send(20L, message);
        verify(notifications).send(21L, message);
    }

    @Test
    @DisplayName("No followers: nothing is sent")
    void noFollowers() {
        service.notifyFollowers(ORGANIZER_ID, "Rock Night");

        verify(notifications, never()).send(any(), any());
    }

    @Test
    @DisplayName("If a notification fails, publishing the event still works")
    void notificationFails() {
        jdbc.answer("SELECT user_id FROM organizer_follows", List.of(20L));
        doThrow(new IllegalStateException("database is down")).when(notifications).send(any(), any());

        service.notifyFollowers(ORGANIZER_ID, "Rock Night"); // must not throw

        verify(notifications).send(any(), any());
    }
}
