package com.eventsapp.ticket.service;

import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.model.Venue;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.repository.RegistrationRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** UNIT TEST (database faked with Mockito) - who can get an e-ticket, and what is printed on it. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TicketInfoServiceTest {

    private static final Long PARTICIPANT_ID = 20L;
    private static final Long BOOKING_ID = 9L;

    @Mock RegistrationRepository registrations;
    @Mock EventRepository events;
    @Mock UserService userService;

    @InjectMocks TicketInfoService service;

    private Registration booking;

    @BeforeEach
    void setUp() {
        Event event = new Event();
        event.setName("Cairo Jazz Night");
        event.setVenue(new Venue("Zed Park", "Sheikh Zayed", null));
        TicketCategory vip = new TicketCategory("VIP", new BigDecimal("400"), 20);
        ReflectionTestUtils.setField(vip, "id", 12L);
        event.getTickets().add(vip);

        booking = new Registration(1L, PARTICIPANT_ID);
        booking.setTicketCode("EH-3F2A-91C0");
        booking.addItem(new RegistrationItem(12L, 2, new BigDecimal("400")));

        when(registrations.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(events.findById(1L)).thenReturn(Optional.of(event));
        when(userService.get(PARTICIPANT_ID)).thenReturn(
                new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null));
    }

    @Test
    @DisplayName("A confirmed booking gives the event, place, ticket type and number of people")
    void confirmedBooking() {
        booking.confirm(null);

        TicketInfo ticket = service.forParticipant(PARTICIPANT_ID, BOOKING_ID);

        assertThat(ticket.eventName()).isEqualTo("Cairo Jazz Night");
        assertThat(ticket.place()).isEqualTo("Zed Park, Sheikh Zayed");
        assertThat(ticket.lines().get(0).ticketType()).isEqualTo("VIP");
        assertThat(ticket.attendees()).isEqualTo(2);
    }

    @Test
    @DisplayName("Someone else's ticket gives 404")
    void notMyTicket() {
        booking.confirm(null);

        assertThatThrownBy(() -> service.forParticipant(21L, BOOKING_ID)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("A booking waiting for approval has no e-ticket yet (409)")
    void pendingBooking() {
        assertThatThrownBy(() -> service.forParticipant(PARTICIPANT_ID, BOOKING_ID))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("PENDING");
    }

    @Test
    @DisplayName("A cancelled booking has no e-ticket (409)")
    void cancelledBooking() {
        booking.confirm(null);
        booking.cancel();

        assertThatThrownBy(() -> service.forParticipant(PARTICIPANT_ID, BOOKING_ID)).isInstanceOf(ConflictException.class);
    }
}
