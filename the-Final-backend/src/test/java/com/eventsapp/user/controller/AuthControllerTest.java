package com.eventsapp.user.controller;

import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.UnauthorizedException;
import com.eventsapp.history.filter.UserHistoryFilter;
import com.eventsapp.user.dto.UserResponse;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * COMPONENT TEST - the sign up / log in REST interface (AuthController + GlobalExceptionHandler).
 * The HTTP request goes through the real Spring MVC layer (URL, JSON, validation, error JSON);
 * only the service behind it is faked. Chapter 8: interface testing (parameter interface + error cases).
 */
@WebMvcTest(controllers = AuthController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = UserHistoryFilter.class))
class AuthControllerTest {

    private static final String SIGN_UP = """
            {"fullName":"Layla Shaheen","email":"layla@eventhub.com","phone":"01001234567",
             "dateOfBirth":"2005-03-01","password":"EventHub#2026","confirmPassword":"EventHub#2026"}
            """;

    @Autowired MockMvc mvc;
    @MockBean AuthService service;

    private static UserResponse layla(Role role) {
        return new UserResponse(20L, "Layla Shaheen", "layla@eventhub.com", role, null,
                LocalDate.of(2005, 3, 1), true, null);
    }

    @Test
    @DisplayName("POST /api/auth/signup with a full form -> 201 Created and the new user as JSON")
    void signUp() throws Exception {
        when(service.register(any())).thenReturn(layla(Role.PARTICIPANT));

        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.role").value("PARTICIPANT"))
                .andExpect(jsonPath("$.dateOfBirth").value("2005-03-01"));
    }

    @Test
    @DisplayName("POST /api/auth/register is the same endpoint as /signup")
    void registerAlias() throws Exception {
        when(service.register(any())).thenReturn(layla(Role.PARTICIPANT));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Sign up with empty required fields -> 400 with one message per field, service not called")
    void signUpMissingFields() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"layla@eventhub.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasItem("fullName: full name is required")))
                .andExpect(jsonPath("$.details", hasItem("password: password is required")));

        verify(service, never()).register(any());
    }

    @Test
    @DisplayName("Sign up with an email that is already used -> 409 Conflict")
    void signUpDuplicateEmail() throws Exception {
        when(service.register(any())).thenThrow(new ConflictException("This email is already registered. Please log in."));

        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("This email is already registered. Please log in."));
    }

    @Test
    @DisplayName("Log in with the right password -> 200 and the user's role")
    void logIn() throws Exception {
        when(service.login(any())).thenReturn(layla(Role.ORGANIZER));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"layla@eventhub.com\",\"password\":\"EventHub#2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ORGANIZER"));
    }

    @Test
    @DisplayName("Log in with a wrong password -> 401 Unauthorized with the error JSON")
    void logInWrongPassword() throws Exception {
        when(service.login(any())).thenThrow(new UnauthorizedException("Invalid email or password."));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"layla@eventhub.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    @DisplayName("Broken JSON -> 400 Bad Request (not a server crash)")
    void malformedJson() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Malformed JSON")));
    }

    @Test
    @DisplayName("GET /api/auth/email-exists answers {\"exists\": true/false}")
    void emailExists() throws Exception {
        when(service.emailExists("layla@eventhub.com")).thenReturn(true);

        mvc.perform(get("/api/auth/email-exists").param("email", "layla@eventhub.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(true));
    }

    @Test
    @DisplayName("A user id that is not a number -> 400 with the parameter name")
    void userIdNotANumber() throws Exception {
        mvc.perform(get("/api/users/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for \"userId\"."));
    }

    @Test
    @DisplayName("Editing an admin profile -> 403 Forbidden")
    void adminProfileForbidden() throws Exception {
        when(service.updateProfile(eq(1L), any()))
                .thenThrow(new ForbiddenException("The admin profile cannot be changed."));

        mvc.perform(put("/api/users/1/profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Admin\",\"email\":\"admin@eventhub.com\"}"))
                .andExpect(status().isForbidden());
    }
}
