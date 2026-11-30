package com.eventsapp.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The admin approves a person who already has an account (email) as an organizer. */
public record PromoteOrganizerRequest(
        @NotBlank(message = "email is required") String email,
        @NotBlank(message = "organization name is required")
        @Size(max = 150, message = "organization name is too long (max 150 characters)") String organizationName,
        @Size(max = 100, message = "department is too long (max 100 characters)") String department,
        @Size(max = 500, message = "bio is too long (max 500 characters)") String bio) {
}
