package com.eventsapp.user.dto;

import jakarta.validation.constraints.NotBlank;

/** Used by everybody: admin, organizer and participant. */
public record LoginRequest(
        @NotBlank(message = "email is required") String email,
        @NotBlank(message = "password is required") String password) {
}
