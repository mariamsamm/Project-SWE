package com.eventsapp.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(
        @NotBlank(message = "full name is required") String fullName,
        @NotBlank(message = "email is required") String email,
        String phone) {
}
