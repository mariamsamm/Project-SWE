package com.eventsapp.history.filter;

import com.eventsapp.history.service.UserHistoryService;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UNIT TEST (database faked with Mockito) - recording the activity history: which requests are saved, and as what. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserHistoryFilterTest {

    private static final Long USER_ID = 20L;

    @Mock UserHistoryService history;
    @Mock UserRepository users;

    private UserHistoryFilter filter;

    @BeforeEach
    void setUp() {
        filter = new UserHistoryFilter(history, users, new ObjectMapper());
        User layla = new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        ReflectionTestUtils.setField(layla, "id", USER_ID);
        when(users.findById(USER_ID)).thenReturn(Optional.of(layla));
        when(users.findByEmailIgnoreCase("layla@eventhub.com")).thenReturn(Optional.of(layla));
    }

    /** Sends a request through the filter; the "backend" behind it answers with this status and JSON. */
    private MockHttpServletResponse send(String method, String path, int status, String answer) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest(method, path), response, (request, res) -> {
            ((jakarta.servlet.http.HttpServletResponse) res).setStatus(status);
            res.getOutputStream().write(answer.getBytes(StandardCharsets.UTF_8));
        });
        return response;
    }

    private void verifySaved(String action, String description, int status) {
        verify(history).record(eq(USER_ID), eq(Role.PARTICIPANT), eq(action), eq(description),
                any(), any(), eq(status), any(), any());
    }

    private void verifyNothingSaved() {
        verify(history, never()).record(any(), any(), any(), any(), any(), any(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("A booking is saved with the event name and ticket code, and the user still gets the answer")
    void booking() throws Exception {
        String json = "{\"eventName\":\"Rock Night\",\"ticketCode\":\"EH-3F2A-91C0\"}";

        MockHttpServletResponse response = send("POST", "/api/participants/20/registrations", 201, json);

        verifySaved("REGISTERED_FOR_EVENT", "Registered for an event - \"Rock Night\" (ticket EH-3F2A-91C0)", 201);
        assertThat(response.getContentAsString()).isEqualTo(json);
    }

    @Test
    @DisplayName("A cancelled booking is saved with its number")
    void cancel() throws Exception {
        send("POST", "/api/participants/20/registrations/9/cancel", 200, "{}");

        verifySaved("CANCELLED_REGISTRATION", "Cancelled registration #9", 200);
    }

    @Test
    @DisplayName("A failed action is saved as FAILED")
    void failedAction() throws Exception {
        send("POST", "/api/participants/20/registrations", 409, "{\"message\":\"Sold out\"}");

        verifySaved("REGISTERED_FOR_EVENT", "Registered for an event (FAILED, HTTP 409)", 409);
    }

    @Test
    @DisplayName("Logging in is saved with the role")
    void login() throws Exception {
        send("POST", "/api/auth/login", 200, "{\"id\":20,\"role\":\"PARTICIPANT\"}");

        verifySaved("LOGIN", "Logged in as PARTICIPANT", 200);
    }

    @Test
    @DisplayName("A changing request without its own rule is saved as OTHER_ACTION")
    void otherAction() throws Exception {
        send("DELETE", "/api/users/20/avatar", 200, "{}");

        verifySaved("OTHER_ACTION", "DELETE /api/users/20/avatar", 200);
    }

    @Test
    @DisplayName("Looking at the history or browsing events is not saved")
    void notSaved() throws Exception {
        send("GET", "/api/users/20/history", 200, "{}");
        send("GET", "/api/events", 200, "[]");

        verifyNothingSaved();
    }

    @Test
    @DisplayName("A user id that doesn't exist is not saved")
    void unknownUser() throws Exception {
        when(users.findById(99L)).thenReturn(Optional.empty());

        send("POST", "/api/participants/99/registrations", 404, "{}");

        verifyNothingSaved();
    }

    @Test
    @DisplayName("If saving the history fails, the user's request still works")
    void historyFails() throws Exception {
        doThrow(new IllegalStateException("database is down")).when(history)
                .record(any(), any(), any(), any(), any(), any(), anyInt(), any(), any());

        MockHttpServletResponse response = send("POST", "/api/participants/20/registrations", 201, "{\"id\":9}");

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getContentAsString()).isEqualTo("{\"id\":9}");
    }
}
