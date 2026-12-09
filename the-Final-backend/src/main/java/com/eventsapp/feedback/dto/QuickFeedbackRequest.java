package com.eventsapp.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The short form on "My feedback": one 1-5 star rating and an optional written feedback. */
public record QuickFeedbackRequest(
        @NotNull(message = "is required")
        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer rating,

        @Size(max = 1000, message = "must be at most 1000 characters")
        String comment) {
}
