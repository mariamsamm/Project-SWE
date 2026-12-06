package com.eventsapp.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * The "Rate Your Experience!" form. Ratings are 1-5 stars.
 * Part A (event & organizer): eventId, eventRating and organizerRating are required together.
 * Part B (website): websiteRating, bookingEaseRating and navigationRating are required together.
 * Send part A, part B or both. Without an eventId it is general website feedback, so part B is required.
 * Comments are optional.
 */
public record FeedbackRequest(
        Long eventId,

        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer eventRating,

        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer organizerRating,

        @Size(max = 1000, message = "must be at most 1000 characters")
        String eventComment,

        @Size(max = 1000, message = "must be at most 1000 characters")
        String organizerComment,

        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer websiteRating,

        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer bookingEaseRating,

        @Min(value = 1, message = "must be between 1 and 5") @Max(value = 5, message = "must be between 1 and 5")
        Integer navigationRating,

        @Size(max = 1000, message = "must be at most 1000 characters")
        String websiteComment) {
}
