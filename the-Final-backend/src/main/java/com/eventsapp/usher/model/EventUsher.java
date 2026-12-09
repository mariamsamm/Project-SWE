package com.eventsapp.usher.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Table "event_ushers": usher X works at event Y, so X may scan the tickets of Y. */
@Entity
@Table(name = "event_ushers")
public class EventUsher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    /** users.id of a user whose role is USHER. */
    @Column(name = "usher_id", nullable = false)
    private Long usherId;

    /** The organizer who assigned the usher. */
    @Column(name = "assigned_by")
    private Long assignedBy;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    public EventUsher() {
    }

    public EventUsher(Long eventId, Long usherId, Long assignedBy) {
        this.eventId = eventId;
        this.usherId = usherId;
        this.assignedBy = assignedBy;
    }

    @PrePersist
    void onCreate() {
        assignedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public Long getUsherId() { return usherId; }
    public Long getAssignedBy() { return assignedBy; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
}
