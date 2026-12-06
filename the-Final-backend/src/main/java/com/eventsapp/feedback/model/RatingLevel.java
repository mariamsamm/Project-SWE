package com.eventsapp.feedback.model;

import com.eventsapp.common.exception.BadRequestException;

/** The 1-5 star scale used by every question of the "Rate Your Experience!" form. */
public enum RatingLevel {
    VERY_POOR(1, "Very Poor"),
    POOR(2, "Poor"),
    AVERAGE(3, "Average"),
    GOOD(4, "Good"),
    EXCELLENT(5, "Excellent");

    public static final int MIN = 1;
    public static final int MAX = 5;

    private final int stars;
    private final String label;

    RatingLevel(int stars, String label) {
        this.stars = stars;
        this.label = label;
    }

    public int getStars() { return stars; }
    public String getLabel() { return label; }

    /** 4 -> GOOD. Throws a 400 error if the number is not 1-5. */
    public static RatingLevel of(int stars) {
        for (RatingLevel level : values()) {
            if (level.stars == stars) return level;
        }
        throw new BadRequestException("A rating must be between " + MIN + " and " + MAX + " stars.");
    }

    /** The label of a rating, or null when the question was not answered. */
    public static String labelOf(Integer stars) {
        return stars == null ? null : of(stars).label;
    }
}
