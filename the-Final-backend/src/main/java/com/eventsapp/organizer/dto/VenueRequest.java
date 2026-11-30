package com.eventsapp.organizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VenueRequest(
        @NotBlank(message = "venue name is required")
        @Size(max = 150, message = "venue name is too long (max 150 characters)") String name,
        @NotBlank(message = "venue location is required")
        @Size(max = 255, message = "venue location is too long (max 255 characters)") String location,
        @Size(max = 255, message = "venue image path is too long (max 255 characters)") String imagePath) {
}
