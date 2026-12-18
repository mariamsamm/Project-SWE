package com.eventsapp.organizer.controller;

import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.history.filter.UserHistoryFilter;
import com.eventsapp.organizer.dto.EventMapper;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.model.Venue;
import com.eventsapp.organizer.service.EventService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * COMPONENT TEST - the organizer's events REST interface (EventController).
 * Checks the URL, the JSON in and out, the validation of the event form and the
 * error status codes. Only the EventService behind it is faked.
 */
@WebMvcTest(controllers = EventController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = UserHistoryFilter.class))
class EventControllerTest {

    private static final String URL = "/api/organizers/7/events";

    private static final String VALID_EVENT = """
            {"name":"Cairo Jazz Night","about":"Live jazz",
             "startDateTime":"2027-01-20T19:00:00","endDateTime":"2027-01-20T22:00:00",
             "registrationDeadline":"2027-01-19T19:00:00",
             "venue":{"name":"Zed Park","location":"Sheikh Zayed"},
             "tickets":[{"name":"General","price":100,"capacity":150}]}
            """;

    @Autowired MockMvc mvc;
    @MockBean EventService service;

    private static EventResponse event(EventStatus status) {
        Event event = new Event();
        ReflectionTestUtils.setField(event, "id", 3L);
        event.setOrganizerId(7L);
        event.setName("Cairo Jazz Night");
        event.setAbout("Live jazz");
        event.setVenue(new Venue("Zed Park", "Sheikh Zayed", null));
        event.setStartDateTime(LocalDateTime.of(2027, 1, 20, 19, 0));
        event.setEndDateTime(LocalDateTime.of(2027, 1, 20, 22, 0));
        event.setRegistrationDeadline(LocalDateTime.of(2027, 1, 19, 19, 0));
        TicketCategory general = new TicketCategory("General", new BigDecimal("100"), 150);
        ReflectionTestUtils.setField(general, "id", 11L);
        event.getTickets().add(general);
        event.setCapacity(150);
        event.setStatus(status);
        return EventMapper.toResponse(event, Map.of(), "Ahmed Khaled", null);
    }

    @Test
    @DisplayName("POST a valid event -> 201 Created as DRAFT")
    void create() throws Exception {
        when(service.create(eq(7L), any())).thenReturn(event(EventStatus.DRAFT));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_EVENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.capacity").value(150));
    }

    @Test
    @DisplayName("An event with no name and no tickets -> 400 with a message per field, service not called")
    void createMissingFields() throws Exception {
        String noNameNoTickets = VALID_EVENT
                .replace("\"name\":\"Cairo Jazz Night\",", "")
                .replace("\"tickets\":[{\"name\":\"General\",\"price\":100,\"capacity\":150}]", "\"tickets\":[]");

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(noNameNoTickets))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem("name: event name is required")))
                .andExpect(jsonPath("$.details", hasItem("tickets: at least one ticket category is required")));

        verify(service, never()).create(any(), any());
    }

    @Test
    @DisplayName("Boundary: a ticket with capacity 0 or a negative price -> 400")
    void badTicket() throws Exception {
        String badTicket = VALID_EVENT.replace("\"price\":100,\"capacity\":150", "\"price\":-1,\"capacity\":0");

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(badTicket))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("capacity must be at least 1"))))
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("cannot be negative"))));
    }

    @Test
    @DisplayName("A date in the wrong format -> 400 Malformed JSON")
    void wrongDateFormat() throws Exception {
        String badDate = VALID_EVENT.replace("2027-01-20T19:00:00", "20/01/2027 7pm");

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(badDate))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Malformed JSON")));
    }

    @Test
    @DisplayName("GET an event that doesn't exist -> 404 with the error JSON")
    void notFound() throws Exception {
        when(service.get(7L, 99L)).thenThrow(new ResourceNotFoundException("Event 99 was not found."));

        mvc.perform(get(URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Event 99 was not found."));
    }

    @Test
    @DisplayName("POST .../3/submit -> 200 and status PENDING_REVIEW")
    void submit() throws Exception {
        when(service.submit(7L, 3L)).thenReturn(event(EventStatus.PENDING_REVIEW));

        mvc.perform(post(URL + "/3/submit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
    }

    @Test
    @DisplayName("DELETE an event -> 204 No Content")
    void deleteEvent() throws Exception {
        mvc.perform(delete(URL + "/3"))
                .andExpect(status().isNoContent());

        verify(service).delete(7L, 3L);
    }

    @Test
    @DisplayName("DELETE an event that has bookings -> 409 Conflict")
    void deleteWithBookings() throws Exception {
        doThrow(new ConflictException("This event has registrations and cannot be deleted."))
                .when(service).delete(7L, 3L);

        mvc.perform(delete(URL + "/3"))
                .andExpect(status().isConflict());
    }
}
