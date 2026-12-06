package com.eventsapp.feedback.dto;

import com.eventsapp.feedback.model.Feedback;
import com.eventsapp.feedback.model.RatingLevel;

import java.time.LocalDateTime;

/** One feedback with the star numbers and their labels ("Good", "Excellent"...). Unanswered parts are null. */
public record FeedbackResponse(
        Long feedbackId,
        Long userId,
        String userName,
        Long eventId,
        String eventName,
        Integer eventRating,
        String eventRatingLabel,
        Integer organizerRating,
        String organizerRatingLabel,
        String eventComment,
        String organizerComment,
        Integer websiteRating,
        String websiteRatingLabel,
        Integer bookingEaseRating,
        String bookingEaseRatingLabel,
        Integer navigationRating,
        String navigationRatingLabel,
        String websiteComment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static FeedbackResponse from(Feedback f, String userName, String eventName) {
        return new FeedbackResponse(
                f.getFeedbackId(), f.getUserId(), userName, f.getEventId(), eventName,
                f.getEventRating(), RatingLevel.labelOf(f.getEventRating()),
                f.getOrganizerRating(), RatingLevel.labelOf(f.getOrganizerRating()),
                f.getEventComment(), f.getOrganizerComment(),
                f.getWebsiteRating(), RatingLevel.labelOf(f.getWebsiteRating()),
                f.getBookingEaseRating(), RatingLevel.labelOf(f.getBookingEaseRating()),
                f.getNavigationRating(), RatingLevel.labelOf(f.getNavigationRating()),
                f.getWebsiteComment(), f.getCreatedAt(), f.getUpdatedAt());
    }
}
