package com.eventsapp.feedback.dto;

import java.util.List;

/** What the frontend needs to draw the form: the title, the two sections with their questions and the star scale. */
public record FeedbackFormResponse(String title, List<Section> sections, List<RatingOption> ratingScale) {

    /** field = the name to use in FeedbackRequest. type = RATING (1-5 stars) or TEXT. */
    public record Question(String field, String text, String type, boolean required) {
    }

    public record Section(String key, String title, List<Question> questions) {
    }

    public record RatingOption(int stars, String label) {
    }
}
