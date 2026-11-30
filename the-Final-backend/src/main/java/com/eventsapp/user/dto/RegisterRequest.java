package com.eventsapp.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Sign up. Everybody who signs up is a PARTICIPANT; an admin can later make a user an ORGANIZER. */
public record RegisterRequest(
        @NotBlank(message = "full name is required") String fullName,
        @NotBlank(message = "email is required") String email,
        String phone,
        @NotNull(message = "date of birth is required (example 2000-05-20)") LocalDate dateOfBirth,
        @NotBlank(message = "password is required") String password,
        @NotBlank(message = "confirm password is required") String confirmPassword) {
}
