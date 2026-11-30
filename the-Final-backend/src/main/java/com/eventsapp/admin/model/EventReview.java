package com.eventsapp.admin.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Table "event_reviews": the history of every admin decision on an event. */
@Entity
@Table(name = "event_reviews")
public class EventReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 20)
    private Decision decision;

    @Column(name = "feedback", length = 1000)
    private String feedback;

    @Column(name = "reviewed_at", nullable = false, updatable = false)
    private LocalDateTime reviewedAt;

    public EventReview() {
    }

    public EventReview(Long eventId, Long adminId, Decision decision, String feedback) {
        this.eventId = eventId;
        this.adminId = adminId;
        this.decision = decision;
        this.feedback = feedback;
    }

    @PrePersist
    void onCreate() {
        reviewedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getAdminId() { return adminId; }
    public Decision getDecision() { return decision; }
    public String getFeedback() { return feedback; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
