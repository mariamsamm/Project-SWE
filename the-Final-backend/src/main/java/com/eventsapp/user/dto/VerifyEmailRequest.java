package com.eventsapp.user.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(
        @NotBlank(message = "email is required") String email,
        @NotBlank(message = "code is required") String code) {
}
