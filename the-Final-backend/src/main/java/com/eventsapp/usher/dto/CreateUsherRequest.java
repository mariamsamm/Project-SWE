package com.eventsapp.usher.dto;

import jakarta.validation.constraints.NotBlank;

/** The admin makes a new usher account. The usher then logs in with /api/auth/login like everybody else. */
public record CreateUsherRequest(
        @NotBlank(message = "full name is required") String fullName,
        @NotBlank(message = "email is required") String email,
        String phone,
        @NotBlank(message = "password is required") String password,
        @NotBlank(message = "confirm password is required") String confirmPassword) {
}
