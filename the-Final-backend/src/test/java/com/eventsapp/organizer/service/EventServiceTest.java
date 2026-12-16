package com.eventsapp.organizer.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.dto.EventRequest;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.dto.TicketRequest;
import com.eventsapp.organizer.dto.VenueRequest;
import com.eventsapp.organizer.model.ApprovalMode;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.Venue;
import com.eventsapp.organizer.repository.CategoryRepository;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.service.SeatService;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked with Mockito) - EventService: the organizer creates, edits, submits and deletes events.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EventServiceTest {

    private static final Long ORGANIZER_ID = 7L;

    @Mock EventRepository repository;
    @Mock CategoryRepository categories;
    @Mock UserService userService;
    @Mock NotificationService notifications;
    @Mock SeatService seats;
    @Mock OrganizerRepository organizerRepository;

    @InjectMocks EventService service;

    @BeforeEach
    void setUp() {
        User organizer = new User("Ahmed Khaled", "ahmed@eventhub.com", "hash", Role.ORGANIZER, null, null);
        when(userService.requireRole(ORGANIZER_ID, Role.ORGANIZER)).thenReturn(organizer);
        when(userService.get(anyLong())).thenReturn(organizer);
        when(repository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static TicketRequest ticket(String name, int capacity) {
        return new TicketRequest(name, new BigDecimal("100"), capacity, null, null, null, null, null);
    }

    private static EventRequest request(LocalDateTime start, LocalDateTime end, LocalDateTime deadline,
                                        List<TicketRequest> tickets) {
        return new EventRequest("Cairo Jazz Night", null, null, start, end, deadline, "Live jazz",
                tickets, new VenueRequest("Zed Park", "Sheikh Zayed", null), List.of("Parking", " "), null);
    }

    private static EventRequest validRequest() {
        LocalDateTime start = LocalDateTime.now().plusDays(10);
        return request(start, start.plusHours(3), start.minusDays(1),
                List.of(ticket("General", 150), ticket("VIP", 50)));
    }

    private static Event existingEvent(EventStatus status) {
        Event event = new Event();
        event.setOrganizerId(ORGANIZER_ID);
        event.setName("Old name");
        event.setStatus(status);
        event.setVenue(new Venue("Zed Park", "Sheikh Zayed", null));
        event.setStartDateTime(LocalDateTime.now().plusDays(5));
        event.setEndDateTime(LocalDateTime.now().plusDays(5).plusHours(2));
        event.setRegistrationDeadline(LocalDateTime.now().plusDays(4));
        return event;
    }

    @Test
    @DisplayName("Create: a valid event is saved as DRAFT with capacity = sum of tickets")
    void createValidEvent() {
        EventResponse r = service.create(ORGANIZER_ID, validRequest());

        assertThat(r.status()).isEqualTo(EventStatus.DRAFT);
        assertThat(r.capacity()).isEqualTo(200);
        assertThat(r.tickets()).hasSize(2);
        assertThat(r.approvalMode()).isEqualTo(ApprovalMode.AUTOMATIC);
        assertThat(r.facilities()).containsExactly("Parking"); // the blank facility is skipped
        verify(repository).save(any(Event.class));
    }

    @Test
    @DisplayName("Create: an event that starts in the past is refused")
    void createInPast() {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        EventRequest r = request(start, start.plusHours(2), start.minusDays(1), List.of(ticket("General", 10)));

        assertThatThrownBy(() -> service.create(ORGANIZER_ID, r))
                .isInstanceOf(BadRequestException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Create: the end must be after the start")
    void endBeforeStart() {
        LocalDateTime start = LocalDateTime.now().plusDays(10);
        EventRequest r = request(start, start, start.minusDays(1), List.of(ticket("General", 10)));

        assertThatThrownBy(() -> service.create(ORGANIZER_ID, r))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("end after it starts");
    }

    @Test
    @DisplayName("Create: the registration deadline must be before the start")
    void deadlineAfterStart() {
        LocalDateTime start = LocalDateTime.now().plusDays(10);
        EventRequest r = request(start, start.plusHours(2), start.plusHours(1), List.of(ticket("General", 10)));

        assertThatThrownBy(() -> service.create(ORGANIZER_ID, r))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    @DisplayName("Create: two ticket categories with the same name are refused (case-insensitive)")
    void duplicateTicketNames() {
        LocalDateTime start = LocalDateTime.now().plusDays(10);
        EventRequest r = request(start, start.plusHours(2), start.minusDays(1),
                List.of(ticket("VIP", 10), ticket("vip ", 5)));

        assertThatThrownBy(() -> service.create(ORGANIZER_ID, r))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("more than once");
    }

    @Test
    @DisplayName("Submit: a draft goes to PENDING_REVIEW and every admin is notified")
    void submitNotifiesAdmins() {
        Event event = existingEvent(EventStatus.DRAFT);
        when(repository.findByIdAndOrganizerId(1L, ORGANIZER_ID)).thenReturn(Optional.of(event));

        EventResponse r = service.submit(ORGANIZER_ID, 1L);

        assertThat(r.status()).isEqualTo(EventStatus.PENDING_REVIEW);
        verify(notifications).sendToAllAdmins(contains("Ahmed Khaled"));
    }

    @Test
    @DisplayName("Update: a PUBLISHED event cannot be edited")
    void updatePublishedRefused() {
        when(repository.findByIdAndOrganizerId(1L, ORGANIZER_ID))
                .thenReturn(Optional.of(existingEvent(EventStatus.PUBLISHED)));

        assertThatThrownBy(() -> service.update(ORGANIZER_ID, 1L, validRequest()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Get: an organizer cannot open another organizer's event (404)")
    void otherOrganizersEvent() {
        when(repository.findByIdAndOrganizerId(99L, ORGANIZER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(ORGANIZER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Delete: an event with registrations cannot be deleted")
    void deleteWithRegistrations() {
        Event event = existingEvent(EventStatus.PUBLISHED);
        when(repository.findByIdAndOrganizerId(1L, ORGANIZER_ID)).thenReturn(Optional.of(event));
        when(seats.hasRegistrations(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(ORGANIZER_ID, 1L))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("Public page: a DRAFT event is not shown (404)")
    void draftNotPublic() {
        when(repository.findById(1L)).thenReturn(Optional.of(existingEvent(EventStatus.DRAFT)));

        assertThatThrownBy(() -> service.getPublished(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
