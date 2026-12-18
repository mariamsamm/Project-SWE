package com.eventsapp.registration.controller;

import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.history.filter.UserHistoryFilter;
import com.eventsapp.registration.dto.RegistrationItemResponse;
import com.eventsapp.registration.dto.RegistrationResponse;
import com.eventsapp.registration.dto.TicketSelection;
import com.eventsapp.registration.model.RegistrationStatus;
import com.eventsapp.registration.service.RegistrationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * COMPONENT TEST - the "book tickets / my tickets" REST interface (ParticipantRegistrationController).
 * Checks the URL, the JSON in and out, the validation rules (1 to 10 tickets per type) and the
 * error status codes. Only the RegistrationService behind it is faked.
 */
@WebMvcTest(controllers = ParticipantRegistrationController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = UserHistoryFilter.class))
class ParticipantRegistrationControllerTest {

    private static final String URL = "/api/participants/20/registrations";

    @Autowired MockMvc mvc;
    @MockBean RegistrationService service;

    private static RegistrationResponse booking(RegistrationStatus status) {
        return new RegistrationResponse(9L, 1L, "Cairo Jazz Night", 20L, "Layla Shaheen", "layla@eventhub.com",
                status, "EH-3F2A-91C0", new BigDecimal("300.00"),
                List.of(new RegistrationItemResponse(11L, "General", 2, new BigDecimal("150.00"))),
                null, null, LocalDateTime.of(2026, 12, 14, 19, 0));
    }

    private static String bookingJson(int quantity) {
        return "{\"eventId\":1,\"items\":[{\"ticketCategoryId\":11,\"quantity\":" + quantity + "}]}";
    }

    @Test
    @DisplayName("POST a valid booking -> 201 Created, ticket code in the JSON, service gets the right values")
    void book() throws Exception {
        when(service.register(eq(20L), eq(1L), anyList())).thenReturn(booking(RegistrationStatus.CONFIRMED));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.ticketCode").value("EH-3F2A-91C0"))
                .andExpect(jsonPath("$.items", hasSize(1)));

        verify(service).register(20L, 1L, List.of(new TicketSelection(11L, 2)));
    }

    @Test
    @DisplayName("Boundary: 1 and 10 tickets of a type are accepted")
    void quantityLimitsAccepted() throws Exception {
        when(service.register(anyLong(), anyLong(), anyList())).thenReturn(booking(RegistrationStatus.CONFIRMED));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(1)))
                .andExpect(status().isCreated());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(10)))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "Boundary: {0} tickets of a type -> 400")
    @ValueSource(ints = {0, 11})
    void quantityOutOfRange(int quantity) throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(quantity)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details[0]", containsString("quantity")));

        verify(service, never()).register(any(), any(), any());
    }

    @Test
    @DisplayName("No tickets chosen -> 400 \"choose at least one ticket\"")
    void emptyItems() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"eventId\":1,\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]", containsString("choose at least one ticket")));
    }

    @Test
    @DisplayName("Sold out (service says conflict) -> 409 with the service's message")
    void soldOut() throws Exception {
        when(service.register(anyLong(), anyLong(), anyList()))
                .thenThrow(new ConflictException("Not enough \"General\" tickets left (1 left)."));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Not enough \"General\" tickets left (1 left)."));
    }

    @Test
    @DisplayName("Booking an event that doesn't exist -> 404")
    void unknownEvent() throws Exception {
        when(service.register(anyLong(), anyLong(), anyList()))
                .thenThrow(new ResourceNotFoundException("Event 1 was not found."));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(bookingJson(1)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET my tickets -> 200 and a JSON list")
    void myTickets() throws Exception {
        when(service.myRegistrations(20L)).thenReturn(List.of(booking(RegistrationStatus.CONFIRMED)));

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].eventName").value("Cairo Jazz Night"));
    }

    @Test
    @DisplayName("POST .../9/cancel -> 200 and status CANCELLED")
    void cancel() throws Exception {
        when(service.cancel(20L, 9L)).thenReturn(booking(RegistrationStatus.CANCELLED));

        mvc.perform(post(URL + "/9/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
