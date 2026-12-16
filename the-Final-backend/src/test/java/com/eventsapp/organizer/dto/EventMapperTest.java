package com.eventsapp.organizer.dto;

import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.model.Venue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UNIT TEST - EventMapper: turns an Event into the JSON the frontend shows
 * (seats left per ticket, seats left in total, "registration open" flag).
 */
class EventMapperTest {

    private Event event;

    @BeforeEach
    void setUp() {
        event = new Event();
        ReflectionTestUtils.setField(event, "id", 1L);
        event.setOrganizerId(7L);
        event.setName("Cairo Jazz Night");
        event.setAbout("Live jazz");
        event.setVenue(new Venue("Zed Park", "Sheikh Zayed", null));
        event.setStartDateTime(LocalDateTime.now().plusDays(10));
        event.setEndDateTime(LocalDateTime.now().plusDays(10).plusHours(3));
        event.setRegistrationDeadline(LocalDateTime.now().plusDays(9));

        TicketCategory general = new TicketCategory("General", new BigDecimal("100.00"), 100);
        ReflectionTestUtils.setField(general, "id", 11L);
        TicketCategory vip = new TicketCategory("VIP", new BigDecimal("400.00"), 20);
        ReflectionTestUtils.setField(vip, "id", 12L);
        event.getTickets().add(general);
        event.getTickets().add(vip);
        event.setCapacity(event.sumTicketCapacity());
    }

    @Test
    @DisplayName("Seats left = capacity minus reserved, per ticket and in total")
    void seatsLeft() {
        EventResponse r = EventMapper.toResponse(event, Map.of(11L, 30, 12L, 5), "Ahmed", "EventHub");

        assertThat(r.capacity()).isEqualTo(120);
        assertThat(r.seatsLeft()).isEqualTo(85);
        assertThat(r.tickets()).extracting(TicketResponse::seatsLeft).containsExactly(70, 15);
        assertThat(r.organizerName()).isEqualTo("Ahmed");
        assertThat(r.organizationName()).isEqualTo("EventHub");
    }

    @Test
    @DisplayName("Seats left never goes below 0 (overbooked boundary)")
    void seatsLeftNeverNegative() {
        EventResponse r = EventMapper.toResponse(event, Map.of(12L, 25), "Ahmed", null);

        assertThat(r.tickets().get(1).seatsLeft()).isZero();
    }

    @Test
    @DisplayName("Registration is open only for a PUBLISHED event before its deadline")
    void registrationOpen() {
        event.publish();
        assertThat(EventMapper.toResponse(event, Map.of(), "A", null).registrationOpen()).isTrue();

        event.setRegistrationDeadline(LocalDateTime.now().minusMinutes(1));
        assertThat(EventMapper.toResponse(event, Map.of(), "A", null).registrationOpen()).isFalse();
    }

    @Test
    @DisplayName("A DRAFT event is not open for registration")
    void draftNotOpen() {
        assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
        assertThat(EventMapper.toResponse(event, Map.of(), "A", null).registrationOpen()).isFalse();
    }

    @Test
    @DisplayName("No category and no admin note -> null category, empty feedback text")
    void emptyOptionalFields() {
        EventResponse r = EventMapper.toResponse(event, Map.of(), "A", null);

        assertThat(r.categoryId()).isNull();
        assertThat(r.categoryName()).isNull();
        assertThat(r.adminFeedback()).isEmpty();
        assertThat(r.venue().name()).isEqualTo("Zed Park");
    }
}
