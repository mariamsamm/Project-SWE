package com.eventsapp.user.dto;

import jakarta.validation.constraints.NotBlank;

public record ResendCodeRequest(
        @NotBlank(message = "email is required") String email) {
}
