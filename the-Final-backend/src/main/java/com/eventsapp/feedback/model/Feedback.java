package com.eventsapp.feedback.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Table "feedback": one answer to the "Rate Your Experience!" form.
 * Part A (event & organizer) is linked to an event. Part B (website) does not need an event,
 * so general website feedback has eventId = null. One row can hold part A, part B or both.
 */
@Entity
@Table(name = "feedback")
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "feedback_id")
    private Long feedbackId;

    /** Who wrote it (users.id). Only this user may edit or delete it. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** null for general website feedback. */
    @Column(name = "event_id")
    private Long eventId;

    // ---------- A. event & organizer experience ----------

    @Column(name = "event_rating")
    private Integer eventRating;

    @Column(name = "organizer_rating")
    private Integer organizerRating;

    /** "What did you like or dislike about the event?" */
    @Column(name = "event_comment", length = 1000)
    private String eventComment;

    /** Optional written comments about the event and its organizer. */
    @Column(name = "organizer_comment", length = 1000)
    private String organizerComment;

    // ---------- B. website experience ----------

    @Column(name = "website_rating")
    private Integer websiteRating;

    /** "Was booking your tickets easy?" */
    @Column(name = "booking_ease_rating")
    private Integer bookingEaseRating;

    /** "Was the website easy to navigate?" */
    @Column(name = "navigation_rating")
    private Integer navigationRating;

    @Column(name = "website_comment", length = 1000)
    private String websiteComment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Feedback() {
    }

    public Feedback(Long userId, Long eventId) {
        this.userId = userId;
        this.eventId = eventId;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** Sets (or clears, with nulls) part A. */
    public void setEventPart(Integer eventRating, Integer organizerRating, String eventComment, String organizerComment) {
        this.eventRating = eventRating;
        this.organizerRating = organizerRating;
        this.eventComment = eventComment;
        this.organizerComment = organizerComment;
    }

    /** Sets (or clears, with nulls) part B. */
    public void setWebsitePart(Integer websiteRating, Integer bookingEaseRating, Integer navigationRating,
                               String websiteComment) {
        this.websiteRating = websiteRating;
        this.bookingEaseRating = bookingEaseRating;
        this.navigationRating = navigationRating;
        this.websiteComment = websiteComment;
    }

    public boolean hasEventPart() { return eventRating != null; }
    public boolean hasWebsitePart() { return websiteRating != null; }

    public Long getFeedbackId() { return feedbackId; }
    public Long getUserId() { return userId; }
    public Long getEventId() { return eventId; }
    public Integer getEventRating() { return eventRating; }
    public Integer getOrganizerRating() { return organizerRating; }
    public String getEventComment() { return eventComment; }
    public String getOrganizerComment() { return organizerComment; }
    public Integer getWebsiteRating() { return websiteRating; }
    public Integer getBookingEaseRating() { return bookingEaseRating; }
    public Integer getNavigationRating() { return navigationRating; }
    public String getWebsiteComment() { return websiteComment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
