package com.eventsapp.organizer.model;

import com.eventsapp.common.exception.ConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table "events": created by an organizer, reviewed by an admin.
 * Life cycle: DRAFT -> PENDING_REVIEW (submitted) -> PUBLISHED / REJECTED / REVISION_REQUIRED (admin decision).
 */
@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** The id of the user (role ORGANIZER) who owns this event. */
    @Column(name = "organizer_id", nullable = false)
    private Long organizerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "about", nullable = false, length = 4000)
    private String about;

    /** Path of the event picture, e.g. /uploads/abc.png */
    @Column(name = "image_path", length = 255)
    private String imagePath;

    @Embedded
    private Venue venue;

    @Column(name = "start_date_time", nullable = false)
    private LocalDateTime startDateTime;

    @Column(name = "end_date_time", nullable = false)
    private LocalDateTime endDateTime;

    @Column(name = "registration_deadline", nullable = false)
    private LocalDateTime registrationDeadline;

    /** Always the sum of the capacities of the ticket categories (the backend keeps it in sync). */
    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_mode", nullable = false, length = 10)
    private ApprovalMode approvalMode = ApprovalMode.AUTOMATIC;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EventStatus status = EventStatus.DRAFT;

    /** The last note the admin wrote (reason of rejection, requested changes...). */
    @Column(name = "admin_feedback", length = 1000)
    private String adminFeedback;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Filled by the database (ON UPDATE CURRENT_TIMESTAMP), read only here. */
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC, id ASC") // the order the organizer chose
    private List<TicketCategory> tickets = new ArrayList<>();

    /** Table "event_facilities" (event_id, facility). */
    @ElementCollection
    @CollectionTable(name = "event_facilities", joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "facility", length = 100)
    private List<String> facilities = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // ---------- life cycle ----------

    public boolean isEditable() {
        return status == EventStatus.DRAFT || status == EventStatus.REVISION_REQUIRED;
    }

    public void requireEditable() {
        if (!isEditable()) {
            throw new ConflictException("Only DRAFT or REVISION_REQUIRED events can be edited (this one is " + status + ").");
        }
    }

    /** Send for admin approval: DRAFT / REVISION_REQUIRED -> PENDING_REVIEW. */
    public void submit() {
        if (!isEditable()) {
            throw new ConflictException("Only DRAFT or REVISION_REQUIRED events can be submitted (this one is " + status + ").");
        }
        status = EventStatus.PENDING_REVIEW;
        submittedAt = LocalDateTime.now();
    }

    public void publish() {
        status = EventStatus.PUBLISHED;
        publishedAt = LocalDateTime.now();
    }

    /** Takes the event off the homepage and gives it back to the organizer. */
    public void unpublish() {
        status = EventStatus.DRAFT;
        publishedAt = null;
    }

    /** Sum of the capacity of all ticket categories. */
    public int sumTicketCapacity() {
        int total = 0;
        for (TicketCategory t : tickets) {
            total += t.getCapacity();
        }
        return total;
    }

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public Long getOrganizerId() { return organizerId; }
    public void setOrganizerId(Long organizerId) { this.organizerId = organizerId; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAbout() { return about; }
    public void setAbout(String about) { this.about = about; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public Venue getVenue() { return venue; }
    public void setVenue(Venue venue) { this.venue = venue; }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public void setStartDateTime(LocalDateTime startDateTime) { this.startDateTime = startDateTime; }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) { this.endDateTime = endDateTime; }
    public LocalDateTime getRegistrationDeadline() { return registrationDeadline; }
    public void setRegistrationDeadline(LocalDateTime registrationDeadline) { this.registrationDeadline = registrationDeadline; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public ApprovalMode getApprovalMode() { return approvalMode; }
    public void setApprovalMode(ApprovalMode approvalMode) { this.approvalMode = approvalMode; }
    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }
    public String getAdminFeedback() { return adminFeedback; }
    public void setAdminFeedback(String adminFeedback) { this.adminFeedback = adminFeedback; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<TicketCategory> getTickets() { return tickets; }
    public List<String> getFacilities() { return facilities; }
}
