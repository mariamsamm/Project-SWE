package com.eventsapp.feedback.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.feedback.dto.FeedbackRequest;
import com.eventsapp.feedback.dto.FeedbackResponse;
import com.eventsapp.feedback.model.Feedback;
import com.eventsapp.feedback.model.RatingLevel;
import com.eventsapp.feedback.repository.FeedbackRepository;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked with Mockito) - "Rate Your Experience!" feedback.
 * Only people who attended can rate an event, once per event; ratings must be 1-5 stars.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FeedbackServiceTest {

    private static final Long USER_ID = 20L;
    private static final Long EVENT_ID = 1L;

    @Mock FeedbackRepository feedback;
    @Mock EventRepository events;
    @Mock RegistrationRepository registrations;
    @Mock UserService userService;

    @InjectMocks FeedbackService service;

    private Event pastEvent;

    @BeforeEach
    void setUp() {
        User user = new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        when(userService.get(anyLong())).thenReturn(user);

        pastEvent = new Event();
        ReflectionTestUtils.setField(pastEvent, "id", EVENT_ID);
        pastEvent.setName("Cairo Jazz Night");
        pastEvent.setStartDateTime(LocalDateTime.now().minusDays(2));
        pastEvent.setEndDateTime(LocalDateTime.now().minusDays(2).plusHours(3));
        pastEvent.publish();
        when(events.findById(EVENT_ID)).thenReturn(Optional.of(pastEvent));

        Registration attended = new Registration(EVENT_ID, USER_ID);
        attended.confirm(null);
        when(registrations.findByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of(attended));

        when(feedback.save(any(Feedback.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static FeedbackRequest eventFeedback(Integer eventRating, Integer organizerRating) {
        return new FeedbackRequest(EVENT_ID, eventRating, organizerRating, "Great sound", null,
                null, null, null, null);
    }

    @Test
    @DisplayName("An attendee rates an event that has ended")
    void rateAttendedEvent() {
        FeedbackResponse r = service.submit(USER_ID, eventFeedback(5, 4));

        assertThat(r.eventRating()).isEqualTo(5);
        assertThat(r.eventRatingLabel()).isEqualTo("Excellent");
        assertThat(r.organizerRatingLabel()).isEqualTo("Good");
        assertThat(r.eventName()).isEqualTo("Cairo Jazz Night");
    }

    @Test
    @DisplayName("Someone without a confirmed ticket cannot rate the event")
    void notAnAttendee() {
        when(registrations.findByUserIdOrderByIdDesc(USER_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> service.submit(USER_ID, eventFeedback(5, 5)))
                .isInstanceOf(ForbiddenException.class);
        verify(feedback, never()).save(any());
    }

    @Test
    @DisplayName("An event cannot be rated twice by the same user")
    void onlyOncePerEvent() {
        when(feedback.existsByUserIdAndEventId(USER_ID, EVENT_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.submit(USER_ID, eventFeedback(5, 5)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Event feedback needs both the event and the organizer rating")
    void missingOrganizerRating() {
        assertThatThrownBy(() -> service.submit(USER_ID, eventFeedback(5, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("organizerRating");
    }

    @ParameterizedTest(name = "{0} stars is outside 1-5 and is refused")
    @ValueSource(ints = {0, 6})
    void ratingOutOfRange(int stars) {
        assertThatThrownBy(() -> service.submit(USER_ID, eventFeedback(stars, 3)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Website-only feedback (no event) is accepted with the 3 website ratings")
    void websiteOnly() {
        FeedbackRequest r = new FeedbackRequest(null, null, null, null, null, 4, 5, 3, "Easy to book");

        FeedbackResponse saved = service.submit(USER_ID, r);

        assertThat(saved.eventId()).isNull();
        assertThat(saved.websiteRating()).isEqualTo(4);
        assertThat(saved.websiteComment()).isEqualTo("Easy to book");
    }

    @Test
    @DisplayName("Website feedback without ratings is refused")
    void websiteWithoutRatings() {
        FeedbackRequest r = new FeedbackRequest(null, null, null, null, null, null, null, null, "hi");

        assertThatThrownBy(() -> service.submit(USER_ID, r)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A user cannot delete someone else's feedback")
    void deleteOthersFeedback() {
        Feedback others = new Feedback(99L, EVENT_ID);
        when(feedback.findById(5L)).thenReturn(Optional.of(others));

        assertThatThrownBy(() -> service.delete(USER_ID, 5L)).isInstanceOf(ForbiddenException.class);
        verify(feedback, never()).delete(any());
    }

    @Test
    @DisplayName("The star scale is 1-5 with labels")
    void ratingScale() {
        assertThat(RatingLevel.of(1).getLabel()).isEqualTo("Very Poor");
        assertThat(RatingLevel.of(5)).isEqualTo(RatingLevel.EXCELLENT);
        assertThat(RatingLevel.labelOf(null)).isNull();
        assertThatThrownBy(() -> RatingLevel.of(0)).isInstanceOf(BadRequestException.class);
    }
}
