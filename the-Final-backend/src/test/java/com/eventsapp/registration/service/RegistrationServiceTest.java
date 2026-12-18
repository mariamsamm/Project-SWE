package com.eventsapp.registration.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.model.ApprovalMode;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.model.Venue;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.TicketSelection;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.ticket.event.TicketConfirmedEvent;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked with Mockito) - RegistrationService: booking tickets, organizer approval, check-in.
 * Boundary values for the number of tickets left (exactly the seats left = OK, one more = refused).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RegistrationServiceTest {

    private static final Long PARTICIPANT_ID = 20L;
    private static final Long ORGANIZER_ID = 7L;
    private static final Long EVENT_ID = 1L;
    private static final Long GENERAL_ID = 11L;

    @Mock EventRepository events;
    @Mock RegistrationRepository registrations;
    @Mock UserService userService;
    @Mock NotificationService notifications;
    @Mock SeatService seats;
    @Mock TicketCodeGenerator codes;
    @Mock ApplicationEventPublisher publisher;

    @InjectMocks RegistrationService service;

    private Event event;
    private TicketCategory general;

    @BeforeEach
    void setUp() {
        User participant = new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        when(userService.requireRole(PARTICIPANT_ID, Role.PARTICIPANT)).thenReturn(participant);
        when(userService.get(anyLong())).thenReturn(participant);

        event = new Event();
        ReflectionTestUtils.setField(event, "id", EVENT_ID);
        event.setOrganizerId(ORGANIZER_ID);
        event.setName("Cairo Jazz Night");
        event.setVenue(new Venue("Zed Park", "Sheikh Zayed", null));
        event.setStartDateTime(LocalDateTime.now().plusDays(10));
        event.setEndDateTime(LocalDateTime.now().plusDays(10).plusHours(3));
        event.setRegistrationDeadline(LocalDateTime.now().plusDays(9));
        general = new TicketCategory("General", new BigDecimal("150.00"), 10);
        ReflectionTestUtils.setField(general, "id", GENERAL_ID);
        event.getTickets().add(general);
        event.publish();

        when(events.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(seats.reservedByCategory(EVENT_ID)).thenReturn(Map.of(GENERAL_ID, 7)); // 3 left
        when(codes.next()).thenReturn("EH-AAAA-1111");
        when(registrations.findFirstByUserIdAndEventIdAndStatusIn(any(), any(), any())).thenReturn(Optional.empty());
        when(registrations.save(any(Registration.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private RegistrationResponse book(int quantity) {
        return service.register(PARTICIPANT_ID, EVENT_ID, List.of(new TicketSelection(GENERAL_ID, quantity)));
    }

    @Test
    @DisplayName("Automatic event: the booking is CONFIRMED at once and the e-ticket email is triggered")
    void automaticBooking() {
        RegistrationResponse r = book(2);

        assertThat(r.status()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(r.ticketCode()).isEqualTo("EH-AAAA-1111");
        assertThat(r.totalAmount()).isEqualByComparingTo("300.00");
        verify(publisher).publishEvent(any(TicketConfirmedEvent.class));
    }

    @Test
    @DisplayName("Manual event: the booking waits as PENDING and no e-ticket is sent yet")
    void manualBooking() {
        event.setApprovalMode(ApprovalMode.MANUAL);

        RegistrationResponse r = book(1);

        assertThat(r.status()).isEqualTo(RegistrationStatus.PENDING);
        verify(publisher, never()).publishEvent(any(Object.class));
        verify(notifications).send(eq(ORGANIZER_ID), any());
    }

    @Test
    @DisplayName("Booking exactly the tickets left works (boundary: 3 of 3)")
    void bookExactlyWhatIsLeft() {
        assertThat(book(3).status()).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    @DisplayName("Booking one more than the tickets left is refused (boundary: 4 of 3)")
    void bookMoreThanLeft() {
        assertThatThrownBy(() -> book(4))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("3 left");
    }

    @Test
    @DisplayName("A participant cannot book the same event twice")
    void noDoubleBooking() {
        when(registrations.findFirstByUserIdAndEventIdAndStatusIn(any(), any(), any()))
                .thenReturn(Optional.of(new Registration(EVENT_ID, PARTICIPANT_ID)));

        assertThatThrownBy(() -> book(1)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Booking after the registration deadline is refused")
    void afterDeadline() {
        event.setRegistrationDeadline(LocalDateTime.now().minusMinutes(1));

        assertThatThrownBy(() -> book(1))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("closed");
    }

    @Test
    @DisplayName("A paused ticket type cannot be booked")
    void pausedTicket() {
        general.setPaused(true);

        assertThatThrownBy(() -> book(1)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Max per order is enforced")
    void maxPerOrder() {
        general.setMaxPerOrder(2);

        assertThatThrownBy(() -> book(3)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("An empty ticket selection is refused")
    void emptySelection() {
        assertThatThrownBy(() -> service.register(PARTICIPANT_ID, EVENT_ID, List.of()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A ticket type from another event is refused")
    void foreignTicketType() {
        assertThatThrownBy(() -> service.register(PARTICIPANT_ID, EVENT_ID, List.of(new TicketSelection(999L, 1))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Check-in with an unknown ticket code gives 404")
    void checkInUnknownCode() {
        when(events.findByIdAndOrganizerId(EVENT_ID, ORGANIZER_ID)).thenReturn(Optional.of(event));
        when(registrations.findByTicketCode("EH-0000-0000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.checkIn(ORGANIZER_ID, EVENT_ID, " eh-0000-0000 "))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Check-in of a ticket for another event is refused")
    void checkInWrongEvent() {
        Registration other = new Registration(2L, PARTICIPANT_ID);
        other.confirm(null);
        when(events.findByIdAndOrganizerId(EVENT_ID, ORGANIZER_ID)).thenReturn(Optional.of(event));
        when(registrations.findByTicketCode("EH-AAAA-1111")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.checkIn(ORGANIZER_ID, EVENT_ID, "EH-AAAA-1111"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("another event");
    }
}
