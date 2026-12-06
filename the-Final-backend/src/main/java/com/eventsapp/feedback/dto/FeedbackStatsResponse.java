package com.eventsapp.feedback.dto;

/**
 * Average ratings (rounded to 2 decimals, null when nobody answered yet) and counts.
 * eventId is null for the numbers of the whole website.
 */
public record FeedbackStatsResponse(
        Long eventId,
        Double averageEventRating,
        Double averageOrganizerRating,
        Double averageWebsiteRating,
        Double averageBookingEaseRating,
        Double averageNavigationRating,
        long totalFeedback,
        long eventFeedbackCount,
        long websiteFeedbackCount) {
}
