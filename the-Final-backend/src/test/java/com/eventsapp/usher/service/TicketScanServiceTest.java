package com.eventsapp.usher.service;

import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.model.Registration;
import com.eventsapp.registration.model.RegistrationItem;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.repository.RegistrationRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import com.eventsapp.usher.dto.ScanOutcome;
import com.eventsapp.usher.dto.ScanResponse;
import com.eventsapp.usher.repository.EventUsherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
 * UNIT TEST (database faked with Mockito) - the usher QR scanner.
 * One test per answer the scanner can give: VALID, ALREADY_USED, INVALID, WRONG_EVENT, CANCELLED, NOT_CONFIRMED.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TicketScanServiceTest {

    private static final Long USHER_ID = 30L;
    private static final Long EVENT_ID = 1L;
    private static final Long TICKET_ID = 100L;
    private static final String CODE = "EH-3F2A-91C0";

    @Mock UserService userService;
    @Mock UserRepository users;
    @Mock EventRepository events;
    @Mock RegistrationRepository registrations;
    @Mock EventUsherRepository assignments;

    @InjectMocks TicketScanService service;

    private Event event;
    private Registration ticket;

    @BeforeEach
    void setUp() {
        event = new Event();
        ReflectionTestUtils.setField(event, "id", EVENT_ID);
        event.setName("Cairo Jazz Night");
        event.setStatus(EventStatus.PUBLISHED);
        TicketCategory vip = new TicketCategory("VIP", new BigDecimal("400"), 20);
        ReflectionTestUtils.setField(vip, "id", 12L);
        event.getTickets().add(vip);

        ticket = new Registration(EVENT_ID, 20L);
        ReflectionTestUtils.setField(ticket, "id", TICKET_ID);
        ticket.setTicketCode(CODE);
        ticket.addItem(new RegistrationItem(12L, 3, new BigDecimal("400")));
        ticket.confirm(null);

        User attendee = new User("Mariam Samir", "m@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        when(users.findById(anyLong())).thenReturn(Optional.of(attendee));
        when(events.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(assignments.existsByEventIdAndUsherId(EVENT_ID, USHER_ID)).thenReturn(true);
        when(registrations.findByTicketCode(CODE)).thenReturn(Optional.of(ticket));
    }

    @Test
    @DisplayName("A: a confirmed, unused ticket is VALID and gets checked in")
    void validTicket() {
        Registration afterUpdate = ticket;
        when(registrations.markCheckedIn(eq(TICKET_ID), eq(USHER_ID), any(LocalDateTime.class),
                eq(RegistrationStatus.CONFIRMED))).thenAnswer(inv -> {
                    afterUpdate.checkIn(USHER_ID);
                    return 1;
                });
        when(registrations.lockById(TICKET_ID)).thenReturn(Optional.of(afterUpdate));

        ScanResponse r = service.scan(USHER_ID, EVENT_ID, "eh-3f2a-91c0 "); // lower case + space also work

        assertThat(r.outcome()).isEqualTo(ScanOutcome.VALID);
        assertThat(r.valid()).isTrue();
        assertThat(r.attendees()).isEqualTo(3);
        assertThat(r.message()).contains("Welcome, Mariam Samir");
    }

    @Test
    @DisplayName("B: a ticket scanned before is ALREADY_USED (not let in twice)")
    void alreadyUsed() {
        ticket.checkIn(USHER_ID);

        ScanResponse r = service.scan(USHER_ID, EVENT_ID, CODE);

        assertThat(r.outcome()).isEqualTo(ScanOutcome.ALREADY_USED);
        assertThat(r.valid()).isFalse();
        verify(registrations, never()).markCheckedIn(any(), any(), any(), any());
    }

    @Test
    @DisplayName("C: a QR code that is not an EventHub ticket is INVALID")
    void notATicket() {
        ScanResponse r = service.scan(USHER_ID, EVENT_ID, "https://example.com");

        assertThat(r.outcome()).isEqualTo(ScanOutcome.INVALID);
        assertThat(r.ticketCode()).isNull();
    }

    @Test
    @DisplayName("C: a well-formed code that no ticket has is INVALID")
    void unknownCode() {
        when(registrations.findByTicketCode("EH-0000-0000")).thenReturn(Optional.empty());

        assertThat(service.scan(USHER_ID, EVENT_ID, "EH-0000-0000").outcome()).isEqualTo(ScanOutcome.INVALID);
    }

    @Test
    @DisplayName("E: a ticket for another event is WRONG_EVENT and leaks no details")
    void wrongEvent() {
        Registration other = new Registration(2L, 20L);
        other.setTicketCode("EH-1111-2222");
        other.confirm(null);
        when(registrations.findByTicketCode("EH-1111-2222")).thenReturn(Optional.of(other));

        ScanResponse r = service.scan(USHER_ID, EVENT_ID, "EH-1111-2222");

        assertThat(r.outcome()).isEqualTo(ScanOutcome.WRONG_EVENT);
        assertThat(r.attendeeName()).isNull();
    }

    @Test
    @DisplayName("D: a cancelled booking is CANCELLED")
    void cancelledTicket() {
        ticket.cancel();

        assertThat(service.scan(USHER_ID, EVENT_ID, CODE).outcome()).isEqualTo(ScanOutcome.CANCELLED);
    }

    @Test
    @DisplayName("A pending booking is NOT_CONFIRMED")
    void pendingTicket() {
        Registration pending = new Registration(EVENT_ID, 20L);
        pending.setTicketCode("EH-AAAA-BBBB");
        when(registrations.findByTicketCode("EH-AAAA-BBBB")).thenReturn(Optional.of(pending));

        assertThat(service.scan(USHER_ID, EVENT_ID, "EH-AAAA-BBBB").outcome()).isEqualTo(ScanOutcome.NOT_CONFIRMED);
    }

    @Test
    @DisplayName("An usher who is not assigned to the event is refused (403)")
    void usherNotAssigned() {
        when(assignments.existsByEventIdAndUsherId(EVENT_ID, USHER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.scan(USHER_ID, EVENT_ID, CODE))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Each outcome maps to the right HTTP status")
    void httpStatuses() {
        assertThat(ScanOutcome.VALID.getHttpStatus()).isEqualTo(HttpStatus.OK);
        assertThat(ScanOutcome.INVALID.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(ScanOutcome.CANCELLED.getHttpStatus()).isEqualTo(HttpStatus.GONE);
        assertThat(ScanOutcome.ALREADY_USED.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
    }
}
